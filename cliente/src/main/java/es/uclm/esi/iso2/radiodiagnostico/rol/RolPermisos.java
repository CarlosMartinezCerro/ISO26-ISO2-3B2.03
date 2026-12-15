package es.uclm.esi.iso2.radiodiagnostico.rol;

import java.util.List;

/** Un rol con los códigos de sus permisos (CdU34). {@code rol} es el código ({@code MEDICO}) y {@code nombre} el texto. */
public record RolPermisos(String rol, String nombre, List<String> permisos) {

    public RolPermisos {
        permisos = permisos == null ? List.of() : List.copyOf(permisos);
    }
}
