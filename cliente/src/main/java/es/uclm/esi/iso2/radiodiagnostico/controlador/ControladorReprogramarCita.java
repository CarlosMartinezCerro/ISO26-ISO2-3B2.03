package es.uclm.esi.iso2.radiodiagnostico.controlador;

public interface ControladorReprogramarCita {

    /** Pide al servidor las citas que coinciden con el texto de la vista y se las pasa. */
    void buscarCitas();

    /** Recoge los datos de la vista, los envía al servidor y muestra el resultado. */
    void reprogramarCita();
}
