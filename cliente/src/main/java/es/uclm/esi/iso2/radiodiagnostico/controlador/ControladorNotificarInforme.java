package es.uclm.esi.iso2.radiodiagnostico.controlador;

/** Controlador del cliente para el CdU7 · Notificar informe. */
public interface ControladorNotificarInforme {

    /** Lee el informe y el canal de la vista y pide al servidor que avise al paciente. */
    void notificar();
}
