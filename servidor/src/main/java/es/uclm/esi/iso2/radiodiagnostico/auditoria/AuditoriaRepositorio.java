package es.uclm.esi.iso2.radiodiagnostico.auditoria;

import java.util.List;

/** Persistencia append-only de auditoría. No admite modificar ni borrar registros. */
public interface AuditoriaRepositorio {
    void guardar(EventoAuditoria evento);
    List<EventoAuditoria> buscar(FiltrosAuditoria filtros);
    long contar(FiltrosAuditoria filtros);
}
