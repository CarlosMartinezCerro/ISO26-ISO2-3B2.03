package es.uclm.esi.iso2.radiodiagnostico.solicitud;

public record ResumenSolicitud(TipoSolicitud tipo, String idSolicitud, String dniPaciente,
                               String tipoPrueba, PrioridadSolicitud prioridad) {
}
