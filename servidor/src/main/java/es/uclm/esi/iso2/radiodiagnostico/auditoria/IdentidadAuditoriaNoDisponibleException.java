package es.uclm.esi.iso2.radiodiagnostico.auditoria;

/** No hay una sesión autenticada que pueda consultarse de forma confiable. */
public class IdentidadAuditoriaNoDisponibleException extends RuntimeException {
    public IdentidadAuditoriaNoDisponibleException() {
        super("Se requiere una identidad autenticada para consultar la auditoría.");
    }
}
