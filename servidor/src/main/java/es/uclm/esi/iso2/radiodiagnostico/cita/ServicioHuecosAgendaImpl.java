package es.uclm.esi.iso2.radiodiagnostico.cita;

import es.uclm.esi.iso2.radiodiagnostico.prueba.RegistroMedicos;
import es.uclm.esi.iso2.radiodiagnostico.prueba.UsuarioNoMedicoException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Implementación del CdU31 (D-026). Reutiliza la agenda del CdU28 y las citas del resto de casos de uso. */
public class ServicioHuecosAgendaImpl implements ServicioHuecosAgenda {

    private final AgendaMedicoRepositorio agendas;
    private final CitaRepositorio citas;
    private final BloqueoHuecoRepositorio bloqueos;
    private final RegistroMedicos medicos;
    private final Clock reloj;

    public ServicioHuecosAgendaImpl(AgendaMedicoRepositorio agendas, CitaRepositorio citas,
                                    BloqueoHuecoRepositorio bloqueos, RegistroMedicos medicos) {
        this(agendas, citas, bloqueos, medicos, Clock.systemDefaultZone());
    }

    /** El reloj se inyecta para poder probar la regla de "no se bloquean ni desbloquean días pasados". */
    public ServicioHuecosAgendaImpl(AgendaMedicoRepositorio agendas, CitaRepositorio citas,
                                    BloqueoHuecoRepositorio bloqueos, RegistroMedicos medicos, Clock reloj) {
        this.agendas = Objects.requireNonNull(agendas, "El repositorio de agendas es obligatorio");
        this.citas = Objects.requireNonNull(citas, "El repositorio de citas es obligatorio");
        this.bloqueos = Objects.requireNonNull(bloqueos, "El repositorio de bloqueos es obligatorio");
        this.medicos = Objects.requireNonNull(medicos, "El registro de médicos es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    @Override
    public HuecosAgenda consultarHuecos(String dniMedico, LocalDate fecha) {
        String dni = validarMedico(dniMedico);
        if (fecha == null) {
            throw new DatosHuecoInvalidosException("El campo fecha es obligatorio.");
        }
        AgendaMedico agenda = buscarAgenda(dni, fecha);
        List<Cita> delDia = citasDeLaAgenda(agenda);
        Map<LocalTime, BloqueoHueco> bloqueados = bloqueos.buscarPorAgenda(dni, fecha).stream()
                .collect(Collectors.toMap(BloqueoHueco::horaInicio, Function.identity()));

        List<Hueco> huecos = new ArrayList<>();
        for (LocalTime inicio = agenda.horaInicio(); inicio.isBefore(agenda.horaFin());
                inicio = inicio.plus(Cita.DURACION)) {
            Optional<Cita> cita = citaEn(delDia, fecha, inicio);
            if (cita.isPresent()) {
                huecos.add(Hueco.ocupado(inicio, cita.get().id()));
            } else if (bloqueados.containsKey(inicio)) {
                huecos.add(Hueco.bloqueado(inicio, bloqueados.get(inicio).motivo()));
            } else {
                huecos.add(Hueco.libre(inicio));
            }
        }
        return new HuecosAgenda(agenda, huecos);
    }

    @Override
    public Hueco bloquearHueco(String dniMedico, LocalDate fecha, LocalTime horaInicio, String motivo) {
        String dni = validarMedico(dniMedico);
        validarFechaGestionable(fecha);
        String motivoLimpio = validarMotivo(motivo);
        AgendaMedico agenda = buscarAgenda(dni, fecha);
        validarHueco(agenda, horaInicio);

        Optional<Cita> cita = citaEn(citasDeLaAgenda(agenda), fecha, horaInicio);
        if (cita.isPresent()) {
            throw new HuecoOcupadoException("El hueco de las " + horaInicio + " tiene la cita "
                    + cita.get().id() + ". Cancélela o reprográmela antes de bloquearlo.");
        }
        if (bloqueos.buscar(dni, fecha, horaInicio).isPresent()) {
            throw new HuecoYaBloqueadoException("El hueco de las " + horaInicio + " ya está bloqueado.");
        }
        bloqueos.guardar(new BloqueoHueco(dni, fecha, horaInicio, agenda.sala(), motivoLimpio));
        return Hueco.bloqueado(horaInicio, motivoLimpio);
    }

    @Override
    public Hueco desbloquearHueco(String dniMedico, LocalDate fecha, LocalTime horaInicio) {
        String dni = validarMedico(dniMedico);
        validarFechaGestionable(fecha);
        AgendaMedico agenda = buscarAgenda(dni, fecha);
        validarHueco(agenda, horaInicio);
        if (!bloqueos.eliminar(dni, fecha, horaInicio)) {
            throw new HuecoNoBloqueadoException("El hueco de las " + horaInicio + " no está bloqueado.");
        }
        return Hueco.libre(horaInicio);
    }

    private AgendaMedico buscarAgenda(String dni, LocalDate fecha) {
        return agendas.buscar(dni, fecha).orElseThrow(() -> new AgendaNoEncontradaException(
                "El médico " + dni + " no tiene agenda el " + fecha + "."));
    }

    /** Las citas canceladas dejan libre su hueco; el resto (asignadas, confirmadas, realizadas) lo ocupan. */
    private List<Cita> citasDeLaAgenda(AgendaMedico agenda) {
        return citas.buscarEntreFechas(agenda.fecha(), agenda.fecha()).stream()
                .filter(cita -> cita.estado() != EstadoCita.CANCELADA && agenda.contiene(cita))
                .toList();
    }

    /** Una cita ocupa el hueco si se solapa con él aunque no empiece justo a su hora. */
    private static Optional<Cita> citaEn(List<Cita> delDia, LocalDate fecha, LocalTime inicio) {
        LocalDateTime inicioHueco = fecha.atTime(inicio);
        LocalDateTime finHueco = inicioHueco.plus(Cita.DURACION);
        return delDia.stream()
                .filter(cita -> cita.fechaHora().isBefore(finHueco)
                        && inicioHueco.isBefore(cita.fechaHora().plus(Cita.DURACION)))
                .findFirst();
    }

    /** El DNI se compara en mayúsculas y sin espacios, como en el CdU28. */
    private String validarMedico(String dniMedico) {
        if (dniMedico == null || dniMedico.isBlank()) {
            throw new DatosHuecoInvalidosException("El campo dniMedico es obligatorio.");
        }
        String dni = dniMedico.trim().toUpperCase(Locale.ROOT);
        if (!medicos.esMedico(dni)) {
            throw new UsuarioNoMedicoException("El DNI " + dni + " no corresponde a un médico registrado.");
        }
        return dni;
    }

    private void validarFechaGestionable(LocalDate fecha) {
        if (fecha == null) {
            throw new DatosHuecoInvalidosException("El campo fecha es obligatorio.");
        }
        if (fecha.isBefore(LocalDate.now(reloj))) {
            throw new DatosHuecoInvalidosException("No se pueden gestionar los huecos de un día pasado.");
        }
    }

    /** La hora tiene que ser el inicio de uno de los huecos de la agenda. */
    private static void validarHueco(AgendaMedico agenda, LocalTime horaInicio) {
        if (horaInicio == null) {
            throw new DatosHuecoInvalidosException("El campo hora es obligatorio.");
        }
        if (horaInicio.isBefore(agenda.horaInicio()) || !horaInicio.isBefore(agenda.horaFin())) {
            throw new DatosHuecoInvalidosException("La hora " + horaInicio + " está fuera de la agenda ("
                    + agenda.horaInicio() + "-" + agenda.horaFin() + ").");
        }
        long tramo = Cita.DURACION.toMinutes();
        long desdeInicio = java.time.Duration.between(agenda.horaInicio(), horaInicio).toMinutes();
        if (horaInicio.getSecond() != 0 || horaInicio.getNano() != 0 || desdeInicio % tramo != 0) {
            throw new DatosHuecoInvalidosException("La hora " + horaInicio
                    + " no es el inicio de ningún hueco (tramos de " + tramo + " minutos).");
        }
    }

    private static String validarMotivo(String motivo) {
        if (motivo == null || motivo.trim().isEmpty()) {
            throw new DatosHuecoInvalidosException("El campo motivo es obligatorio.");
        }
        String limpio = motivo.trim();
        if (limpio.length() > LONGITUD_MAXIMA_MOTIVO) {
            throw new DatosHuecoInvalidosException("El motivo no puede tener más de " + LONGITUD_MAXIMA_MOTIVO
                    + " caracteres.");
        }
        return limpio;
    }
}
