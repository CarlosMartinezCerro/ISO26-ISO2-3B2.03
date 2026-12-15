package es.uclm.esi.iso2.radiodiagnostico.estadisticas;

import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioCitas;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.ServicioEncuestas;
import es.uclm.esi.iso2.radiodiagnostico.paciente.ServicioPacientes;
import es.uclm.esi.iso2.radiodiagnostico.prueba.ServicioSolicitudSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ServicioSolicitudes;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ServicioEstadisticasImpl implements ServicioEstadisticas {

    public static final String AVISO_PACIENTES = "No se han podido obtener los pacientes.";
    public static final String AVISO_SOLICITUDES_DIAGNOSTICAS =
            "No se han podido obtener las solicitudes diagnósticas.";
    public static final String AVISO_SOLICITUDES_SEGUIMIENTO =
            "No se han podido obtener las solicitudes de seguimiento.";
    public static final String AVISO_CITAS = "No se han podido obtener las citas.";
    public static final String AVISO_ENCUESTAS = "No se han podido obtener las encuestas.";

    private static final Logger LOGGER = LoggerFactory.getLogger(ServicioEstadisticasImpl.class);

    private final ServicioPacientes pacientes;
    private final ServicioSolicitudes solicitudesDiagnosticas;
    private final ServicioSolicitudSeguimiento solicitudesSeguimiento;
    private final ServicioCitas citas;
    private final ServicioEncuestas encuestas;

    public ServicioEstadisticasImpl(ServicioPacientes pacientes,
                                    ServicioSolicitudes solicitudesDiagnosticas,
                                    ServicioSolicitudSeguimiento solicitudesSeguimiento,
                                    ServicioCitas citas,
                                    ServicioEncuestas encuestas) {
        this.pacientes = Objects.requireNonNull(pacientes, "El servicio de pacientes es obligatorio");
        this.solicitudesDiagnosticas = Objects.requireNonNull(
                solicitudesDiagnosticas, "El servicio de solicitudes diagnósticas es obligatorio");
        this.solicitudesSeguimiento = Objects.requireNonNull(
                solicitudesSeguimiento, "El servicio de solicitudes de seguimiento es obligatorio");
        this.citas = Objects.requireNonNull(citas, "El servicio de citas es obligatorio");
        this.encuestas = Objects.requireNonNull(encuestas, "El servicio de encuestas es obligatorio");
    }

    @Override
    public Estadisticas getEstadisticas() {
        List<String> avisos = new ArrayList<>();

        Integer numPacientes = null;
        try {
            numPacientes = pacientes.getNumPacientes();
        } catch (RuntimeException e) {
            registrarAviso(AVISO_PACIENTES, e, avisos);
        }

        Integer numSolicitudesDiagnosticas = null;
        Map<PrioridadSolicitud, Integer> prioridadesDiagnosticas = null;
        try {
            numSolicitudesDiagnosticas = solicitudesDiagnosticas.getNumSolicitudes();
            prioridadesDiagnosticas = Objects.requireNonNull(
                    solicitudesDiagnosticas.getPrioridadSolicitudes(), "Las prioridades diagnósticas son nulas");
        } catch (RuntimeException e) {
            registrarAviso(AVISO_SOLICITUDES_DIAGNOSTICAS, e, avisos);
        }

        Integer numSolicitudesSeguimiento = null;
        Map<PrioridadSolicitud, Integer> prioridadesSeguimiento = null;
        try {
            numSolicitudesSeguimiento = solicitudesSeguimiento.getNumSolicitudes();
            prioridadesSeguimiento = Objects.requireNonNull(
                    solicitudesSeguimiento.getPrioridadSolicitudes(), "Las prioridades de seguimiento son nulas");
        } catch (RuntimeException e) {
            registrarAviso(AVISO_SOLICITUDES_SEGUIMIENTO, e, avisos);
        }

        Map<PrioridadSolicitud, Integer> solicitudesPorPrioridad =
                prioridadesDiagnosticas == null && prioridadesSeguimiento == null
                        ? null : combinarPrioridades(prioridadesDiagnosticas, prioridadesSeguimiento);

        Integer numCitas = null;
        Integer citasAsignadas = null;
        Integer citasConfirmadas = null;
        Integer citasRealizadas = null;
        Integer citasCanceladas = null;
        try {
            numCitas = citas.getNumCitas();
            Map<EstadoCita, Integer> porEstado = Objects.requireNonNull(
                    citas.getEstadosCitas(), "Los estados de las citas son nulos");
            citasAsignadas = valor(porEstado, EstadoCita.ASIGNADA);
            citasConfirmadas = valor(porEstado, EstadoCita.CONFIRMADA);
            citasRealizadas = valor(porEstado, EstadoCita.REALIZADA);
            citasCanceladas = valor(porEstado, EstadoCita.CANCELADA);
        } catch (RuntimeException e) {
            registrarAviso(AVISO_CITAS, e, avisos);
        }

        List<PuntuacionMedico> puntuacionesMedicos = List.of();
        PuntuacionMedia puntuacionMedia = null;
        try {
            puntuacionesMedicos = Objects.requireNonNull(
                    encuestas.getPuntuacionesMedicos(), "Las puntuaciones por médico son nulas");
            puntuacionMedia = Objects.requireNonNull(
                    encuestas.getPuntuacionMedia(), "La puntuación media es nula");
        } catch (RuntimeException e) {
            registrarAviso(AVISO_ENCUESTAS, e, avisos);
            puntuacionesMedicos = List.of();
            puntuacionMedia = null;
        }

        return new Estadisticas(numPacientes, numSolicitudesDiagnosticas, numSolicitudesSeguimiento,
                solicitudesPorPrioridad, numCitas, citasAsignadas, citasConfirmadas, citasRealizadas, citasCanceladas,
                puntuacionesMedicos, puntuacionMedia, List.copyOf(avisos));
    }

    private static Map<PrioridadSolicitud, Integer> combinarPrioridades(
            Map<PrioridadSolicitud, Integer> diagnosticas,
            Map<PrioridadSolicitud, Integer> seguimiento) {
        Map<PrioridadSolicitud, Integer> resultado = new EnumMap<>(PrioridadSolicitud.class);
        for (PrioridadSolicitud prioridad : PrioridadSolicitud.values()) {
            resultado.put(prioridad, valor(diagnosticas, prioridad) + valor(seguimiento, prioridad));
        }
        return resultado;
    }

    private static int valor(Map<?, Integer> valores, Enum<?> clave) {
        if (valores == null) {
            return 0;
        }
        Integer valor = valores.get(clave);
        return valor == null ? 0 : valor;
    }

    private static void registrarAviso(String mensaje, RuntimeException error, List<String> avisos) {
        LOGGER.warn(mensaje, error);
        avisos.add(mensaje);
    }
}
