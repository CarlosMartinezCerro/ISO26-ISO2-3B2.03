package es.uclm.esi.iso2.radiodiagnostico.rol;

import java.util.List;

/** Respuesta del servidor en el CdU34: si ha ido bien, el mensaje, los roles y el catálogo de permisos. */
public record ResultadoRoles(boolean correcto, String mensaje, List<RolPermisos> roles,
        List<PermisoDisponible> permisos) {

    public ResultadoRoles {
        roles = roles == null ? List.of() : List.copyOf(roles);
        permisos = permisos == null ? List.of() : List.copyOf(permisos);
    }
}
