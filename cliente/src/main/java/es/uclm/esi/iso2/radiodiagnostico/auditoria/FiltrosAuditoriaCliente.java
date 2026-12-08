package es.uclm.esi.iso2.radiodiagnostico.auditoria;

import java.time.Instant;

/** Filtros del cliente, validados también por el servidor. */
public record FiltrosAuditoriaCliente(Instant desde, Instant hasta, String accion, String recurso,
                                      String resultado, String actor, int pagina, int tamanoPagina) {
    public FiltrosAuditoriaCliente {
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new IllegalArgumentException("La fecha inicial debe ser anterior o igual a la final.");
        }
        if (pagina < 0 || tamanoPagina < 1 || tamanoPagina > 100) {
            throw new IllegalArgumentException("La página o su tamaño no son válidos.");
        }
    }
}
