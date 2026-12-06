package es.uclm.esi.iso2.radiodiagnostico.rol;

import java.util.List;

/**
 * Respuesta del CdU34: si ha ido bien, el mensaje para el usuario, los roles afectados con sus permisos y el
 * catálogo de permisos que se pueden dar.
 */
public record ResultadoRoles(boolean correcto, String mensaje, List<RolPermisos> roles,
        List<PermisoDisponible> permisos) {

    public ResultadoRoles {
        roles = roles == null ? List.of() : List.copyOf(roles);
        permisos = permisos == null ? List.of() : List.copyOf(permisos);
    }

    public static ResultadoRoles correcto(String mensaje, List<RolPermisos> roles) {
        return new ResultadoRoles(true, mensaje, roles, PermisoDisponible.catalogo());
    }

    public static ResultadoRoles error(String mensaje) {
        return new ResultadoRoles(false, mensaje, List.of(), List.of());
    }
}
