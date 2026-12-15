package es.uclm.esi.iso2.radiodiagnostico.controlador;

public interface ControladorGestionarPrioridades {

    /** Pide al servidor las solicitudes pendientes con el filtro de la vista y se las pasa. */
    void consultarPendientes();

    /** Recoge el cambio de la vista, lo envía al servidor, muestra el resultado y refresca la tabla. */
    void cambiarPrioridad();
}
