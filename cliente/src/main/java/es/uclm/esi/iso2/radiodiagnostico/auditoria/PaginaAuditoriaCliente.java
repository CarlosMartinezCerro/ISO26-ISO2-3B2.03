package es.uclm.esi.iso2.radiodiagnostico.auditoria;

import java.util.List;

public record PaginaAuditoriaCliente(List<EventoAuditoriaCliente> eventos, long total,
                                     int pagina, int tamanoPagina) {
    public PaginaAuditoriaCliente {
        eventos = eventos == null ? List.of() : List.copyOf(eventos);
    }
}
