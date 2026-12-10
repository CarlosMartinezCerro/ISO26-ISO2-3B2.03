package es.uclm.esi.iso2.radiodiagnostico.controlador;

/** CdU37 · Registrar admisión: acciones de los botones de la ventana. */
public interface ControladorRegistrarAdmision {

    /** Registra la llegada del paciente a la cita escrita. */
    void registrarAdmision();

    /** Muestra las admisiones del día indicado. */
    void consultarAdmisiones();
}
