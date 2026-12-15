package es.uclm.esi.iso2.radiodiagnostico.auditoria;

import java.time.Instant;
import java.util.Locale;

/** Filtros validados de la consulta paginada de auditoría. */
public record FiltrosAuditoria(Instant desde, Instant hasta, String accion, String recurso,
                               String resultado, String actor, int pagina, int tamanoPagina) {
    public static final int TAMANO_MAXIMO_PAGINA = 100;

    public FiltrosAuditoria {
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new IllegalArgumentException("desde debe ser anterior o igual a hasta.");
        }
        if (pagina < 0) {
            throw new IllegalArgumentException("pagina debe ser mayor o igual que cero.");
        }
        if (tamanoPagina < 1 || tamanoPagina > TAMANO_MAXIMO_PAGINA) {
            throw new IllegalArgumentException("tamanoPagina debe estar entre 1 y 100.");
        }
        accion = limpiar(accion, "accion");
        recurso = limpiar(recurso, "recurso");
        resultado = limpiar(resultado, "resultado");
        actor = limpiar(actor, "actor");
        if (resultado != null) {
            try {
                resultado = ResultadoAuditoria.valueOf(resultado.toUpperCase(Locale.ROOT)).name();
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("resultado no es un resultado de auditoría válido.");
            }
        }
    }

    private static String limpiar(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String limpio = valor.trim();
        if (limpio.length() > 255) {
            throw new IllegalArgumentException(campo + " supera 255 caracteres.");
        }
        return limpio;
    }
}
