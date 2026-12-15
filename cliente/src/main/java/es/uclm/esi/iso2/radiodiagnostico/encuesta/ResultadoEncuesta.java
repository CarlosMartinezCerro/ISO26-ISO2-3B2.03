package es.uclm.esi.iso2.radiodiagnostico.encuesta;

/** Respuesta del servidor al CdU9: si se ha guardado la encuesta, el mensaje para el paciente y su código. */
public record ResultadoEncuesta(boolean correcto, String mensaje, String idEncuesta) {
}
