package es.uclm.esi.iso2.radiodiagnostico.auditoria;

/** La identidad existe, pero no dispone del permiso necesario para consultar la auditoría. */
public class AccesoAuditoriaDenegadoException extends RuntimeException {
    public AccesoAuditoriaDenegadoException() {
        super("El usuario no tiene permiso para consultar la auditoría.");
    }
}
