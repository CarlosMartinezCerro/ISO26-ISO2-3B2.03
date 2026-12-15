package es.uclm.esi.iso2.radiodiagnostico.rol;

import java.util.List;

/** CdU34 · Configurar roles y permisos: lo que el cliente pide al servidor. */
public interface ClienteRoles {

    /** @return todos los roles con sus permisos y el catálogo de permisos */
    ResultadoRoles consultar();

    /** Sustituye los permisos del rol por los indicados (códigos de permiso). */
    ResultadoRoles configurar(String rol, List<String> permisos);

    /** Devuelve el rol a sus permisos por defecto. */
    ResultadoRoles restablecer(String rol);
}
