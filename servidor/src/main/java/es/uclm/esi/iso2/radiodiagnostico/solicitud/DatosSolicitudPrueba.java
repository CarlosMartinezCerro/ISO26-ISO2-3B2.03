package es.uclm.esi.iso2.radiodiagnostico.solicitud;

public record DatosSolicitudPrueba(String dniMedico, String tipoPrueba, PrioridadSolicitud prioridad, String dniPaciente) {

    /** Compatibilidad de construcción para clientes antiguos; el servicio rechazará el DNI ausente. */
    public DatosSolicitudPrueba(String tipoPrueba, PrioridadSolicitud prioridad) {
        this(null, tipoPrueba, prioridad, null);
    }
    public DatosSolicitudPrueba(String dniMedico, String tipoPrueba, PrioridadSolicitud prioridad) {
        this(dniMedico, tipoPrueba, prioridad, null);
    }
}
