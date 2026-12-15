package es.uclm.esi.iso2.radiodiagnostico.rol;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Un rol con sus permisos, tal y como se envía al cliente (CdU34): el código del rol ({@code MEDICO}), su nombre
 * ({@code Médico}) y los códigos de sus permisos, en el orden de {@link Permiso}.
 */
public record RolPermisos(String rol, String nombre, List<String> permisos) {

    public RolPermisos {
        Objects.requireNonNull(rol, "El rol es obligatorio");
        permisos = permisos == null ? List.of() : List.copyOf(permisos);
    }

    public static RolPermisos de(Rol rol, Set<Permiso> permisos) {
        return new RolPermisos(rol.name(), rol.nombre(),
                permisos.stream().sorted().map(Permiso::name).toList());
    }
}
