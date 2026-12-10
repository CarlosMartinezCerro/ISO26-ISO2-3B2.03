package es.uclm.esi.iso2.radiodiagnostico.informeoperativo;

import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaMedico;
import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaMedicoRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.cita.Cancelacion;
import es.uclm.esi.iso2.radiodiagnostico.cita.CancelacionRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.ParametrosSistema;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudPrueba;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudRepositorio;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Implementación del CdU32 con las reglas de D-029. Solo lee: no cambia citas, agendas, solicitudes ni
 * cancelaciones.
 */
public class ServicioInformesOperativosImpl implements ServicioInformesOperativos {

    /** Periodo más largo que se puede pedir, para que el informe no recorra años de agendas. */
    public static final int DIAS_MAXIMOS = 366;

    static final String SIN_MOTIVO = "Sin motivo";
    static final String DESDE_POSTERIOR = "La fecha desde no puede ser posterior a la fecha hasta.";
    static final String PERIODO_LARGO = "El periodo no puede pasar de " + DIAS_MAXIMOS + " días.";

    private final AgendaMedicoRepositorio agendas;
    private final CitaRepositorio citas;
    private final SolicitudRepositorio solicitudes;
    private final CancelacionRepositorio cancelaciones;
    private final ParametrosSistema parametros;

    /** Con la duración de las citas por defecto (30 minutos). */
    public ServicioInformesOperativosImpl(AgendaMedicoRepositorio agendas, CitaRepositorio citas,
            SolicitudRepositorio solicitudes, CancelacionRepositorio cancelaciones) {
        this(agendas, citas, solicitudes, cancelaciones, ParametrosSistema.POR_DEFECTO);
    }

    /** Con la duración de las citas configurada en el CdU33 (D-026). */
    public ServicioInformesOperativosImpl(AgendaMedicoRepositorio agendas, CitaRepositorio citas,
            SolicitudRepositorio solicitudes, CancelacionRepositorio cancelaciones, ParametrosSistema parametros) {
        this.agendas = Objects.requireNonNull(agendas, "El repositorio de agendas es obligatorio");
        this.citas = Objects.requireNonNull(citas, "El repositorio de citas es obligatorio");
        this.solicitudes = Objects.requireNonNull(solicitudes, "El repositorio de solicitudes es obligatorio");
        this.cancelaciones = Objects.requireNonNull(cancelaciones, "El repositorio de cancelaciones es obligatorio");
        this.parametros = Objects.requireNonNull(parametros, "Los parámetros del sistema son obligatorios");
    }

    @Override
    public InformeOperativo generar(String textoDesde, String textoHasta) {
        LocalDate desde = fecha("desde", textoDesde);
        LocalDate hasta = fecha("hasta", textoHasta);
        if (desde.isAfter(hasta)) {
            throw new DatosInformeInvalidosException(DESDE_POSTERIOR);
        }
        if (ChronoUnit.DAYS.between(desde, hasta) + 1 > DIAS_MAXIMOS) {
            throw new DatosInformeInvalidosException(PERIODO_LARGO);
        }

        List<Cita> delPeriodo = citas.buscarEntreFechas(desde, hasta);
        List<OcupacionAgenda> ocupacion = ocupacion(desde, hasta, delPeriodo);
        int huecos = ocupacion.stream().mapToInt(OcupacionAgenda::huecos).sum();
        int ocupados = ocupacion.stream().mapToInt(OcupacionAgenda::ocupados).sum();

        List<MotivoCancelacion> motivos = motivos(desde, hasta);
        int canceladas = (int) delPeriodo.stream().filter(c -> c.estado() == EstadoCita.CANCELADA).count();

        return new InformeOperativo(desde, hasta, ocupacion, huecos, ocupados, porcentaje(ocupados, huecos),
                espera(delPeriodo), delPeriodo.size(), canceladas, porcentaje(canceladas, delPeriodo.size()),
                motivos);
    }

    private static LocalDate fecha(String campo, String texto) {
        if (texto == null || texto.isBlank()) {
            throw new DatosInformeInvalidosException("La fecha " + campo + " es obligatoria.");
        }
        try {
            return LocalDate.parse(texto.trim());
        } catch (DateTimeParseException e) {
            throw new DatosInformeInvalidosException(
                    "La fecha " + campo + " no tiene el formato aaaa-mm-dd: " + texto.trim() + ".");
        }
    }

    /** Agendas del periodo ordenadas por día, sala y médico, con sus citas no canceladas. */
    private List<OcupacionAgenda> ocupacion(LocalDate desde, LocalDate hasta, List<Cita> delPeriodo) {
        List<Cita> activas = delPeriodo.stream().filter(c -> c.estado() != EstadoCita.CANCELADA).toList();
        Duration duracion = parametros.horario().duracion();
        List<OcupacionAgenda> resultado = new ArrayList<>();
        for (LocalDate dia = desde; !dia.isAfter(hasta); dia = dia.plusDays(1)) {
            for (AgendaMedico agenda : agendas.buscarPorFecha(dia)) {
                int huecos = (int) (Duration.between(agenda.horaInicio(), agenda.horaFin()).toMinutes()
                        / duracion.toMinutes());
                // Dos citas no pueden pisarse en una sala (CdU25, CdU26), pero por si acaso nunca más del 100 %.
                int ocupados = (int) Math.min(huecos,
                        activas.stream().filter(cita -> agenda.contiene(cita, duracion)).count());
                resultado.add(new OcupacionAgenda(agenda.dniMedico(), agenda.fecha(), agenda.sala(),
                        agenda.horaInicio(), agenda.horaFin(), huecos, ocupados, porcentaje(ocupados, huecos)));
            }
        }
        resultado.sort(Comparator.comparing(OcupacionAgenda::fecha)
                .thenComparing(OcupacionAgenda::sala, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(OcupacionAgenda::dniMedico));
        return resultado;
    }

    /** Espera de las citas no canceladas: de la fecha de la solicitud al día de la cita. */
    private TiempoEspera espera(List<Cita> delPeriodo) {
        List<Long> dias = new ArrayList<>();
        int sinFecha = 0;
        for (Cita cita : delPeriodo) {
            if (cita.estado() == EstadoCita.CANCELADA) {
                continue;
            }
            Optional<SolicitudPrueba> solicitud = cita.idSolicitud() == null ? Optional.empty()
                    : solicitudes.buscarPorId(cita.idSolicitud());
            if (solicitud.isEmpty() || solicitud.get().fechaSolicitud() == null || cita.fechaHora() == null) {
                sinFecha++;
                continue;
            }
            long espera = ChronoUnit.DAYS.between(solicitud.get().fechaSolicitud().toLocalDate(),
                    cita.fechaHora().toLocalDate());
            // Una cita anterior a su solicitud es un dato erróneo: cuenta como espera 0, no negativa.
            dias.add(Math.max(0, espera));
        }
        if (dias.isEmpty()) {
            return new TiempoEspera(0, sinFecha, 0, 0, 0);
        }
        double media = dias.stream().mapToLong(Long::longValue).average().orElse(0);
        return new TiempoEspera(dias.size(), sinFecha, redondear(media),
                dias.stream().mapToLong(Long::longValue).min().orElse(0),
                dias.stream().mapToLong(Long::longValue).max().orElse(0));
    }

    /** Motivos de las cancelaciones de citas del periodo, de más a menos veces y, si empatan, por orden alfabético. */
    private List<MotivoCancelacion> motivos(LocalDate desde, LocalDate hasta) {
        Map<String, Integer> veces = new TreeMap<>();
        for (Cancelacion cancelacion : cancelaciones.buscarTodas()) {
            Cita cita = cancelacion.cita();
            if (cita == null || cita.fechaHora() == null) {
                continue;
            }
            LocalDate dia = cita.fechaHora().toLocalDate();
            if (dia.isBefore(desde) || dia.isAfter(hasta)) {
                continue;
            }
            String motivo = cancelacion.motivo() == null || cancelacion.motivo().isBlank()
                    ? SIN_MOTIVO : cancelacion.motivo().trim();
            veces.merge(motivo, 1, Integer::sum);
        }
        return veces.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .map(entrada -> new MotivoCancelacion(entrada.getKey(), entrada.getValue()))
                .toList();
    }

    /** Porcentaje con un decimal; 0 si no hay total. */
    static double porcentaje(int parte, int total) {
        return total == 0 ? 0 : redondear(100.0 * parte / total);
    }

    private static double redondear(double valor) {
        return Math.round(valor * 10) / 10.0;
    }
}
