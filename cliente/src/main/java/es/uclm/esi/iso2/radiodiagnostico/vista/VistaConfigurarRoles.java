package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.rol.PermisoDisponible;
import es.uclm.esi.iso2.radiodiagnostico.rol.RolPermisos;
import java.util.List;

/** CdU34 · Configurar roles y permisos: lo que el controlador necesita de la vista (MVC, D-007). */
public interface VistaConfigurarRoles {

    /** Llena la lista de roles y crea una casilla por cada permiso del catálogo. */
    void mostrarRoles(List<RolPermisos> roles, List<PermisoDisponible> permisos);

    /** @return el código del rol elegido ({@code MEDICO}), o null si no hay ninguno */
    String obtenerRolSeleccionado();

    /** Marca exactamente las casillas de esos códigos de permiso y desmarca el resto. */
    void marcarPermisos(List<String> permisos);

    /** @return los códigos de los permisos marcados, en el orden del catálogo */
    List<String> obtenerPermisosMarcados();

    void mostrarExito(String mensaje);

    void mostrarError(String mensaje);
}
