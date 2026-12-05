package es.uclm.esi.iso2.radiodiagnostico.notificacion;

/** Acceso del cliente a la API del CdU7 · Notificar informe. */
public interface ClienteNotificacionInforme {

    /**
     * Pide al servidor que avise al paciente de que su informe está disponible.
     *
     * @param idInforme número del informe
     * @param canal {@code "SMS"} o {@code "APLICACION"}
     * @return el resultado del servidor, tanto si avisa como si rechaza la petición
     * @throws ErrorComunicacionException si no se puede contactar con el servidor o su respuesta no es válida
     */
    ResultadoNotificacion notificarInforme(long idInforme, String canal);
}
