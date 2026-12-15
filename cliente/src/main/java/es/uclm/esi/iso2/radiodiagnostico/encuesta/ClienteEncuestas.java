package es.uclm.esi.iso2.radiodiagnostico.encuesta;

/** Acceso del cliente a la API del CdU9 · Responder encuesta de satisfacción. */
public interface ClienteEncuestas {

    /**
     * Envía las respuestas de la encuesta de una cita.
     *
     * @param datos código de la cita (obligatorio), DNI, valoraciones y comentario
     * @return el resultado del servidor, tanto si guarda la encuesta como si la rechaza
     * @throws IllegalArgumentException si faltan los datos o el código de la cita
     * @throws ErrorComunicacionException si no se puede contactar con el servidor o su respuesta no es válida
     */
    ResultadoEncuesta responder(DatosEncuesta datos);
}
