package es.uclm.esi.iso2.radiodiagnostico.controlador;

public interface ControladorConfigurarParametros {

    /** Pide al servidor los parámetros actuales y se los pasa a la vista. */
    void cargar();

    /** Envía el horario de la vista y, si se guarda, recarga los parámetros. */
    void cambiarHorario();

    /** Vuelve al horario por defecto y recarga los parámetros. */
    void restablecerHorario();

    /** Da de alta el tipo de prueba de la vista y recarga los parámetros. */
    void darDeAltaTipoPrueba();

    /** Guarda los cambios del tipo de prueba seleccionado y recarga los parámetros. */
    void modificarTipoPrueba();
}
