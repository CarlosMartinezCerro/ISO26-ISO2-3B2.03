package es.uclm.esi.iso2.radiodiagnostico.rol;

import java.util.List;

/** CdU34 · Configurar roles y permisos (RF-25). */
public interface ServicioRoles {

    /** @return todos los roles con sus permisos actuales */
    List<RolPermisos> consultar();

    /**
     * Sustituye los permisos de un rol.
     *
     * @param rol      código del rol ({@code MEDICO}), sin distinguir mayúsculas
     * @param permisos códigos de los permisos que tendrá el rol; los repetidos cuentan una vez
     * @return el rol con los permisos guardados
     * @throws DatosRolInvalidosException         si falta el rol, falta la lista o algún permiso no existe
     * @throws RolNoEncontradoException            si el rol no existe
     * @throws ConfiguracionRolConflictoException si el administrador se quedaría sin poder gestionar roles
     */
    RolPermisos configurar(String rol, List<String> permisos);

    /**
     * Devuelve un rol a sus permisos por defecto ({@link PermisosPorDefecto}).
     *
     * @throws DatosRolInvalidosException si falta el rol
     * @throws RolNoEncontradoException   si el rol no existe
     */
    RolPermisos restablecer(String rol);

    /**
     * Para el resto de casos de uso (por ejemplo, el CdU38 al iniciar sesión).
     *
     * @return si el rol tiene ahora mismo el permiso; false si alguno de los dos es null
     */
    boolean tienePermiso(Rol rol, Permiso permiso);
}
