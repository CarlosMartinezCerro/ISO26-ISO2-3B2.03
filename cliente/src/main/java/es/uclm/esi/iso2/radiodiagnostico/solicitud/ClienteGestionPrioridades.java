package es.uclm.esi.iso2.radiodiagnostico.solicitud;

/** Comunicación del cliente con el servidor para el CdU30. */
public interface ClienteGestionPrioridades {

    /**
     * Solicitudes pendientes de cita, ordenadas por prioridad y antigüedad.
     *
     * @param prioridad URGENTE, PREFERENTE u ORDINARIO; null para todas
     * @throws ErrorComunicacionException si no se puede contactar con el servidor
     */
    ResultadoConsultaPrioridades consultarPendientes(String prioridad);

    /** @throws ErrorComunicacionException si no se puede contactar con el servidor */
    ResultadoCambioPrioridad cambiarPrioridad(DatosCambioPrioridad datos);
}
