package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import java.time.LocalDateTime;

/**
 * Prueba diagnóstica solicitada por un médico que hay que citar.
 *
 * @param fechaSolicitud cuándo la pidió el médico (CdU12); null en las solicitudes históricas,
 *                       anteriores a guardarla. El CdU30 la usa para ordenar por antigüedad.
 */
public record SolicitudPrueba(String id, String dniPaciente, String dniMedico, String tipoPrueba,
                              PrioridadSolicitud prioridad, EstadoSolicitud estado,
                              LocalDateTime fechaSolicitud) {

    /** Compatibilidad con solicitudes cuya fecha no se conoce (anteriores al CdU30). */
    public SolicitudPrueba(String id, String dniPaciente, String dniMedico, String tipoPrueba,
                           PrioridadSolicitud prioridad, EstadoSolicitud estado) {
        this(id, dniPaciente, dniMedico, tipoPrueba, prioridad, estado, null);
    }

    /** Compatibilidad con solicitudes históricas cuyo médico responsable no se conoce. */
    public SolicitudPrueba(String id, String dniPaciente, String tipoPrueba,
                           PrioridadSolicitud prioridad, EstadoSolicitud estado) {
        this(id, dniPaciente, null, tipoPrueba, prioridad, estado, null);
    }

    public SolicitudPrueba conEstado(EstadoSolicitud nuevoEstado) {
        return new SolicitudPrueba(id, dniPaciente, dniMedico, tipoPrueba, prioridad, nuevoEstado, fechaSolicitud);
    }

    /** Conserva el médico y la fecha: antes se perdía el médico al cambiar la prioridad (CdU29). */
    public SolicitudPrueba conPrioridad(PrioridadSolicitud nuevaPrioridad) {
        return new SolicitudPrueba(id, dniPaciente, dniMedico, tipoPrueba, nuevaPrioridad, estado, fechaSolicitud);
    }
}
