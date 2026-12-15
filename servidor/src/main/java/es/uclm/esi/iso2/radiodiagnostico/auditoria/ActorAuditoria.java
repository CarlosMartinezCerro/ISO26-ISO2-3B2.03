package es.uclm.esi.iso2.radiodiagnostico.auditoria;

/** Identidad confiable que solo puede construir el servidor desde su contexto autenticado. */
public record ActorAuditoria(String identificador, String rol) {
    public ActorAuditoria {
        if (identificador == null || identificador.isBlank() || rol == null || rol.isBlank()) {
            throw new IllegalArgumentException("La identidad autenticada está incompleta.");
        }
    }
}
