package es.uclm.esi.iso2.radiodiagnostico.cita;

/** Resultado interno del servicio al completar la reprogramación y tratar de notificar. */
public record ResultadoReprogramacionConNotificacion(
        Cita cita, EstadoNotificacionReprogramacion estadoNotificacion, String detalleNotificacion) {
}
