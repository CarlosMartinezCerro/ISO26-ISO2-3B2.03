package es.uclm.esi.iso2.radiodiagnostico.controlador;

/** CdU34 · Configurar roles y permisos: acciones de la ventana (MVC, D-007). */
public interface ControladorConfigurarRoles {

    /** Pide al servidor los roles y el catálogo de permisos y los muestra. */
    void cargar();

    /** Marca en la vista los permisos del rol elegido. */
    void seleccionarRol();

    /** Guarda los permisos marcados para el rol elegido. */
    void guardar();

    /** Devuelve el rol elegido a sus permisos por defecto. */
    void restablecer();
}
