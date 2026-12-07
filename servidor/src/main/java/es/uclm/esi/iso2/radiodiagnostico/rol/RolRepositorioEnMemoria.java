package es.uclm.esi.iso2.radiodiagnostico.rol;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Permisos de los roles en memoria (D-022, como las agendas del CdU28 en D-021). Arranca con
 * {@link PermisosPorDefecto}. Los métodos son {@code synchronized} porque Javalin atiende peticiones en paralelo.
 */
public class RolRepositorioEnMemoria implements RolRepositorio {

    private final Map<Rol, Set<Permiso>> permisos = new EnumMap<>(Rol.class);

    public RolRepositorioEnMemoria() {
        PermisosPorDefecto.todos().forEach((rol, iniciales) -> permisos.put(rol, copia(iniciales)));
    }

    @Override
    public synchronized Set<Permiso> permisos(Rol rol) {
        Objects.requireNonNull(rol, "El rol es obligatorio");
        return copia(permisos.get(rol));
    }

    @Override
    public synchronized Map<Rol, Set<Permiso>> todos() {
        Map<Rol, Set<Permiso>> resultado = new EnumMap<>(Rol.class);
        permisos.forEach((rol, actuales) -> resultado.put(rol, copia(actuales)));
        return resultado;
    }

    @Override
    public synchronized void guardar(Rol rol, Set<Permiso> nuevos) {
        Objects.requireNonNull(rol, "El rol es obligatorio");
        Objects.requireNonNull(nuevos, "Los permisos son obligatorios");
        permisos.put(rol, copia(nuevos));
    }

    /** EnumSet.copyOf falla con una colección vacía que no sea EnumSet; así no. */
    private static Set<Permiso> copia(Set<Permiso> origen) {
        Set<Permiso> resultado = EnumSet.noneOf(Permiso.class);
        resultado.addAll(origen);
        return resultado;
    }
}
