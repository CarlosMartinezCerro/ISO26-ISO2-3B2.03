package es.uclm.esi.iso2.radiodiagnostico.cita;

/** Respuesta que el servidor devuelve al cliente tras intentar reprogramar una cita. */
public record ResultadoReprogramacion(
        boolean correcto, String mensaje, EstadoNotificacionReprogramacion estadoNotificacion) {

    /** Mantiene compatibilidad con los usos que solo conocen el resultado de CdU26. */
    public ResultadoReprogramacion(boolean correcto, String mensaje) {
        this(correcto, mensaje, correcto ? null : EstadoNotificacionReprogramacion.NO_APLICA);
    }
}
