package es.uclm.esi.iso2.radiodiagnostico.rol;

import java.util.Map;
import java.util.Set;

/** Dónde se guardan los permisos de cada rol (CdU34, D-024). */
public interface RolRepositorio {

    /** @return los permisos actuales del rol (una copia: modificarla no cambia lo guardado) */
    Set<Permiso> permisos(Rol rol);

    /** @return todos los roles con sus permisos actuales, en el orden de {@link Rol} */
    Map<Rol, Set<Permiso>> todos();

    /** Sustituye los permisos del rol por los indicados. */
    void guardar(Rol rol, Set<Permiso> permisos);
}
