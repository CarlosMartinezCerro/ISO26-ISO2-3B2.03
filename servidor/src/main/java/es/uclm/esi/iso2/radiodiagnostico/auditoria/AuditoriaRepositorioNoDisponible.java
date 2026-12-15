package es.uclm.esi.iso2.radiodiagnostico.auditoria;

import java.util.List;

/** Repositorio cerrado para arranques locales sin MySQL: ninguna operación se acepta sin auditoría. */
public class AuditoriaRepositorioNoDisponible implements AuditoriaRepositorio {
    private ErrorAuditoriaException noDisponible() {
        return new ErrorAuditoriaException("La persistencia de auditoría no está disponible.", null);
    }

    @Override public void guardar(EventoAuditoria evento) { throw noDisponible(); }
    @Override public List<EventoAuditoria> buscar(FiltrosAuditoria filtros) { throw noDisponible(); }
    @Override public long contar(FiltrosAuditoria filtros) { throw noDisponible(); }
}
