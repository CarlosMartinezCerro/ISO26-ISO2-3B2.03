package es.uclm.esi.iso2.radiodiagnostico.controlador;

/** CdU31 · Gestionar huecos de agenda: acciones de los botones de la ventana. */
public interface ControladorGestionarHuecos {

    /** Muestra los huecos de la agenda del médico para el día indicado. */
    void consultarHuecos();

    /** Bloquea el hueco seleccionado con el motivo escrito. */
    void bloquearHueco();

    /** Desbloquea el hueco seleccionado. */
    void desbloquearHueco();
}
