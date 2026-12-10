package es.uclm.esi.iso2.radiodiagnostico.estadisticas;

import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import es.uclm.esi.iso2.radiodiagnostico.prueba.EstadoRepeticionSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.RegistroMedicos;
import es.uclm.esi.iso2.radiodiagnostico.prueba.RepeticionSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.SolicitudSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.SolicitudSeguimientoRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.prueba.UsuarioNoMedicoException;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudPrueba;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudRepositorio;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

/** Implementación del CdU21: lee solicitudes, citas y seguimientos del médico y calcula sus estadísticas. */
public class ServicioEstadisticasMedicoImpl implements ServicioEstadisticasMedico {

    private final SolicitudRepositorio solicitudes;
    private final CitaRepositorio citas;
    private final SolicitudSeguimientoRepositorio seguimientos;
    private final RegistroMedicos medicos;
    private final Clock reloj;

    public ServicioEstadisticasMedicoImpl(SolicitudRepositorio solicitudes, CitaRepositorio citas,
                                          SolicitudSeguimientoRepositorio seguimientos, RegistroMedicos medicos) {
        this(solicitudes, citas, seguimientos, medicos, Clock.systemDefaultZone());
    }

    public ServicioEstadisticasMedicoImpl(SolicitudRepositorio solicitudes, CitaRepositorio citas,
                                          SolicitudSeguimientoRepositorio seguimientos, RegistroMedicos medicos,
                                          Clock reloj) {
        this.solicitudes = Objects.requireNonNull(solicitudes, "El repositorio de solicitudes es obligatorio");
        this.citas = Objects.requireNonNull(citas, "El repositorio de citas es obligatorio");
        this.seguimientos = Objects.requireNonNull(seguimientos, "El repositorio de seguimientos es obligatorio");
        this.medicos = Objects.requireNonNull(medicos, "El registro de médicos es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    @Override
    public EstadisticasSolicitudesMedico consultar(String dniMedico, LocalDate desde, LocalDate hasta) {
        if (dniMedico == null || dniMedico.isBlank()) {
            throw new DatosEstadisticasInvalidosException("El DNI del médico es obligatorio.");
        }
        String dni = dniMedico.trim().toUpperCase(Locale.ROOT);
        if (!medicos.esMedico(dni)) {
            throw new UsuarioNoMedicoException("El usuario " + dni + " no es un médico.");
        }
        LocalDate hoy = LocalDate.now(reloj);
        LocalDate fin = hasta == null ? hoy : hasta;
        if (fin.isAfter(hoy)) {
            throw new DatosEstadisticasInvalidosException("La fecha de fin no puede ser posterior a hoy.");
        }
        if (desde != null && desde.isAfter(fin)) {
            throw new DatosEstadisticasInvalidosException(
                    "La fecha de inicio no puede ser posterior a la fecha de fin.");
        }

        int total = 0;
        int pendientes = 0;
        int citadas = 0;
        int canceladas = 0;
        List<Long> esperas = new ArrayList<>();
        Map<String, Integer> porTipo = new TreeMap<>();
        Map<String, Integer> porSala = new TreeMap<>();
        int realizadas = 0;
        for (SolicitudPrueba solicitud : solicitudes.buscarPorMedico(dni)) {
            if (!enPeriodo(solicitud.fechaSolicitud(), desde, fin)) {
                continue;
            }
            total++;
            if (solicitud.estado() == EstadoSolicitud.PENDIENTE) {
                pendientes++;
            } else if (solicitud.estado() == EstadoSolicitud.CITADA) {
                citadas++;
            } else {
                canceladas++;
                continue;
            }
            Optional<Cita> cita = citas.buscarPorSolicitud(solicitud.id());
            if (cita.isEmpty() || cita.get().estado() == EstadoCita.CANCELADA) {
                continue;
            }
            porTipo.merge(cita.get().tipoPrueba(), 1, Integer::sum);
            porSala.merge(cita.get().sala(), 1, Integer::sum);
            if (cita.get().estado() == EstadoCita.REALIZADA) {
                realizadas++;
            }
            if (solicitud.fechaSolicitud() != null) {
                // PF-1: una cita anterior a su solicitud (dato incoherente) no da una espera negativa.
                esperas.add(Math.max(0, ChronoUnit.DAYS.between(solicitud.fechaSolicitud().toLocalDate(),
                        cita.get().fechaHora().toLocalDate())));
            }
        }

        int vencidas = 0;
        int repeticionesCitadas = 0;
        for (SolicitudSeguimiento seguimiento : seguimientos.buscarPorMedico(dni)) {
            for (RepeticionSeguimiento repeticion : seguimiento.repeticiones()) {
                LocalDate prevista = repeticion.fechaPrevista();
                if (repeticion.estado() == EstadoRepeticionSeguimiento.CANCELADA
                        || (desde != null && prevista.isBefore(desde)) || prevista.isAfter(fin)) {
                    continue;
                }
                vencidas++;
                if (repeticion.estado() == EstadoRepeticionSeguimiento.CITADA) {
                    repeticionesCitadas++;
                }
            }
        }

        return new EstadisticasSolicitudesMedico(dni, desde, fin, total, pendientes, citadas, canceladas,
                esperas.size(),
                esperas.isEmpty() ? null : redondear(esperas.stream().mapToLong(Long::longValue).average().orElse(0)),
                esperas.isEmpty() ? null : esperas.stream().mapToLong(Long::longValue).min().stream()
                        .mapToObj(d -> (int) d).findFirst().orElse(null),
                esperas.isEmpty() ? null : esperas.stream().mapToLong(Long::longValue).max().stream()
                        .mapToObj(d -> (int) d).findFirst().orElse(null),
                porTipo, porSala, realizadas, vencidas, repeticionesCitadas,
                vencidas == 0 ? null : redondear(repeticionesCitadas * 100.0 / vencidas));
    }

    /** Una solicitud sin fecha solo cuenta si el periodo no tiene inicio. */
    static boolean enPeriodo(LocalDateTime fecha, LocalDate desde, LocalDate fin) {
        if (fecha == null) {
            return desde == null;
        }
        LocalDate dia = fecha.toLocalDate();
        return (desde == null || !dia.isBefore(desde)) && !dia.isAfter(fin);
    }

    static double redondear(double valor) {
        return Math.round(valor * 10) / 10.0;
    }
}
