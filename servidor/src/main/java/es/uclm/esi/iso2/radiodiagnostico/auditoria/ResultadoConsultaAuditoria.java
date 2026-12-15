package es.uclm.esi.iso2.radiodiagnostico.auditoria;

/** Respuesta REST paginada del historial de auditoría. */
public record ResultadoConsultaAuditoria(boolean correcto, String mensaje, PaginaAuditoria pagina) {
    public static ResultadoConsultaAuditoria correcto(PaginaAuditoria pagina) {
        return new ResultadoConsultaAuditoria(true, "Eventos de auditoría consultados.", pagina);
    }

    public static ResultadoConsultaAuditoria error(String mensaje) {
        return new ResultadoConsultaAuditoria(false, mensaje, null);
    }
}
