package es.uclm.esi.iso2.radiodiagnostico.auditoria;

import java.util.List;

public record PaginaAuditoriaCliente(List<EventoAuditoriaCliente> eventos, long total,
                                     int pagina, int tamanoPagina) {
    public PaginaAuditoriaCliente {
        eventos = eventos == null ? List.of() : List.copyOf(eventos);
        if (total < 0 || pagina < 0 || tamanoPagina < 1 || tamanoPagina > 100) {
            throw new IllegalArgumentException("Los metadatos de paginacion no son validos.");
        }
    }
}
