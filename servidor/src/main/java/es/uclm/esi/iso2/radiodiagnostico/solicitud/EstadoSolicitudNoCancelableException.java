package es.uclm.esi.iso2.radiodiagnostico.solicitud;

public class EstadoSolicitudNoCancelableException extends RuntimeException {
    public EstadoSolicitudNoCancelableException(String mensaje) {
        super(mensaje);
    }
}
