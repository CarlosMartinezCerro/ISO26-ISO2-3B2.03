package es.uclm.esi.iso2.radiodiagnostico.controlador;

/** CdU8 · Comunicar incidencia: acciones de los botones de la ventana. */
public interface ControladorComunicarIncidencia {

    /** Envía la incidencia escrita en el formulario. */
    void comunicarIncidencia();

    /** Muestra las incidencias que ha comunicado el paciente. */
    void consultarIncidencias();
}
