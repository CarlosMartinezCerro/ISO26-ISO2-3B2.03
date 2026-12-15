package es.uclm.esi.iso2.radiodiagnostico.auditoria;

/** Error de transporte o de respuesta de la API de auditoría. */
public class ErrorComunicacionAuditoriaException extends RuntimeException {
    public ErrorComunicacionAuditoriaException(String mensaje, Throwable causa) { super(mensaje, causa); }
}
