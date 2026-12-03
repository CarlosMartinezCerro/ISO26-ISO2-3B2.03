package es.uclm.esi.iso2.radiodiagnostico.controlador;

public interface ControladorConsultarEstado {

    /** Pide al servidor las solicitudes del médico indicado en la vista y se las pasa. */
    void consultarSolicitudes();

    /** Pide al servidor la agenda entre las fechas indicadas en la vista y se la pasa. */
    void consultarAgenda();
}
