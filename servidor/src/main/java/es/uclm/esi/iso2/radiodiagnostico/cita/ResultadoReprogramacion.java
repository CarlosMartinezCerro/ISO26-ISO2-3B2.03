package es.uclm.esi.iso2.radiodiagnostico.cita;

/** Respuesta que el servidor devuelve al cliente tras intentar reprogramar una cita. */
public record ResultadoReprogramacion(boolean correcto, String mensaje) {
}
