package es.uclm.esi.iso2.radiodiagnostico.cita;

/** Respuesta que el servidor devuelve al cliente tras intentar cancelar una cita. */
public record ResultadoCancelacion(boolean correcto, String mensaje) {
}
