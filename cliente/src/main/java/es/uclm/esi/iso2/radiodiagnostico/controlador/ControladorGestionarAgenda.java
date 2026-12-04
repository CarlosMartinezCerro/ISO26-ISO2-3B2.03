package es.uclm.esi.iso2.radiodiagnostico.controlador;

/** CdU28 · Gestionar agenda médico: acciones de los botones de la ventana. */
public interface ControladorGestionarAgenda {

    /** Muestra la agenda del médico para el día indicado. */
    void consultarAgenda();

    /** Crea o modifica la agenda con la franja y la sala escritas. */
    void guardarAgenda();

    /** Pide confirmación y cierra la agenda del día. */
    void cerrarAgenda();
}
