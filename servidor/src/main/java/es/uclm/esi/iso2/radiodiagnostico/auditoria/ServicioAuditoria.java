package es.uclm.esi.iso2.radiodiagnostico.auditoria;

/** Casos de uso de escritura y consulta de auditoría. */
public interface ServicioAuditoria {
    void registrar(EventoAuditoria evento);
    PaginaAuditoria consultar(FiltrosAuditoria filtros, ActorAuditoria actor);
}
