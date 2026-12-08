package es.uclm.esi.iso2.radiodiagnostico.auditoria;

import java.util.List;

/** Página inmutable de resultados de auditoría. */
public record PaginaAuditoria(List<EventoAuditoria> eventos, long total, int pagina, int tamanoPagina) {
    public PaginaAuditoria {
        eventos = eventos == null ? List.of() : List.copyOf(eventos);
        if (total < 0 || pagina < 0 || tamanoPagina < 1 || tamanoPagina > FiltrosAuditoria.TAMANO_MAXIMO_PAGINA) {
            throw new IllegalArgumentException("Los metadatos de paginación no son válidos.");
        }
    }
}
