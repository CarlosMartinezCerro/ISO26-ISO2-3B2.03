package es.uclm.esi.iso2.radiodiagnostico.controlador;

/** Controlador del cliente para el CdU9 · Responder encuesta de satisfacción. */
public interface ControladorResponderEncuesta {

    /** Lee la encuesta de la vista, la comprueba y la envía al servidor. */
    void enviar();
}
