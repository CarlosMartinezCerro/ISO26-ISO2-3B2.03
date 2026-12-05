package es.uclm.esi.iso2.radiodiagnostico.solicitud;

/** Prueba diagnóstica solicitada por un médico que hay que citar. */
public record SolicitudPrueba(String id, String dniPaciente, String dniMedico, String tipoPrueba,
                              PrioridadSolicitud prioridad, EstadoSolicitud estado) {

    /** Compatibilidad con solicitudes históricas cuyo médico responsable no se conoce. */
    public SolicitudPrueba(String id, String dniPaciente, String tipoPrueba,
                           PrioridadSolicitud prioridad, EstadoSolicitud estado) {
        this(id, dniPaciente, null, tipoPrueba, prioridad, estado);
    }

    public SolicitudPrueba conEstado(EstadoSolicitud nuevoEstado) {
        return new SolicitudPrueba(id, dniPaciente, dniMedico, tipoPrueba, prioridad, nuevoEstado);
    }

    public SolicitudPrueba conPrioridad(PrioridadSolicitud nuevaPrioridad) {
        return new SolicitudPrueba(id, dniPaciente, tipoPrueba, nuevaPrioridad, estado);
    }
}
