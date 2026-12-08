package es.uclm.esi.iso2.radiodiagnostico.auditoria;

import java.util.List;

/** Persistencia append-only de auditoría. No admite modificar ni borrar registros. */
public interface AuditoriaRepositorio {
    void guardar(EventoAuditoria evento);
    List<EventoAuditoria> buscar(FiltrosAuditoria filtros);
    long contar(FiltrosAuditoria filtros);

    /** Devuelve filas y total de una misma vista lógica del histórico. */
    default PaginaAuditoria consultarPagina(FiltrosAuditoria filtros) {
        return new PaginaAuditoria(buscar(filtros), contar(filtros), filtros.pagina(), filtros.tamanoPagina());
    }
}
