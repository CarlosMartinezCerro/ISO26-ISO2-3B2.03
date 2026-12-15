package es.uclm.esi.iso2.radiodiagnostico.rol;

import java.util.Arrays;
import java.util.List;

/** Un permiso del catálogo, con su código y su descripción, para que el cliente pueda mostrarlo (CdU34). */
public record PermisoDisponible(String codigo, String descripcion) {

    /** @return todos los permisos del sistema, en el orden de {@link Permiso} */
    public static List<PermisoDisponible> catalogo() {
        return Arrays.stream(Permiso.values())
                .map(permiso -> new PermisoDisponible(permiso.name(), permiso.descripcion()))
                .toList();
    }
}
