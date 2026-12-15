package es.uclm.esi.iso2.radiodiagnostico.encuesta;

/** Respuesta de la API del CdU9: si se ha guardado la encuesta, el mensaje para el paciente y su código. */
public record ResultadoEncuesta(boolean correcto, String mensaje, String idEncuesta) {
}
