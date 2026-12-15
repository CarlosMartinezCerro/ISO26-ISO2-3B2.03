package es.uclm.esi.iso2.radiodiagnostico.auditoria;

/** Fallo al persistir o consultar la auditoría. */
public class ErrorAuditoriaException extends RuntimeException {
    public ErrorAuditoriaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
