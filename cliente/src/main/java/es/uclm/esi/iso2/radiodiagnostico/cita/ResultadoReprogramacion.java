package es.uclm.esi.iso2.radiodiagnostico.cita;

public record ResultadoReprogramacion(
        boolean correcto, String mensaje, EstadoNotificacionReprogramacion estadoNotificacion) {

    public ResultadoReprogramacion(boolean correcto, String mensaje) {
        this(correcto, mensaje, correcto ? null : EstadoNotificacionReprogramacion.NO_APLICA);
    }
}
