package es.uclm.esi.iso2.radiodiagnostico.configuracion;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Tipo de prueba del catálogo (CdU33, D-026). Es el catálogo único que leen la solicitud de pruebas
 * diagnósticas (CdU12) y la de seguimiento (CdU13).
 *
 * @param admiteSeguimiento si se puede pedir como prueba de seguimiento periódica (CdU13)
 * @param disponible        si los médicos la pueden solicitar; un tipo desactivado no se borra
 */
public record TipoPrueba(String nombre, boolean admiteSeguimiento, boolean disponible) {

    /**
     * El catálogo que había antes del CdU33: los tipos de {@code solicitud.CatalogoPruebas} (CdU12), en el mismo
     * orden, con la marca de seguimiento de {@code prueba.CatalogoTiposPruebaSimulado} (CdU13).
     */
    public static final List<TipoPrueba> POR_DEFECTO = List.of(
            new TipoPrueba("Radiografía", false, true),
            new TipoPrueba("Ecografía", true, true),
            new TipoPrueba("Mamografía", true, true),
            new TipoPrueba("TAC", true, true),
            new TipoPrueba("Resonancia magnética", true, true));

    /** Marcas diacríticas que quedan sueltas tras la descomposición NFD (tildes, diéresis...). */
    private static final Pattern DIACRITICOS = Pattern.compile("\\p{M}+");

    /**
     * Dos nombres son el mismo tipo si coinciden sin los espacios de los extremos, sin distinguir mayúsculas
     * y sin distinguir tildes (CdU33, PX-1): «Ecografia» es «Ecografía», como en la clave de MySQL.
     */
    public static String normalizar(String nombre) {
        if (nombre == null) {
            return null;
        }
        String sinTildes = DIACRITICOS.matcher(Normalizer.normalize(nombre.trim(), Normalizer.Form.NFD)).replaceAll("");
        return sinTildes.toLowerCase(Locale.ROOT);
    }

    public boolean seLlama(String otroNombre) {
        return normalizar(nombre).equals(normalizar(otroNombre));
    }
}
