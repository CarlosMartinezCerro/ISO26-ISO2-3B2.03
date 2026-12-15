package es.uclm.esi.iso2.radiodiagnostico.incidencia;

/**
 * Cuerpo de {@code POST /pacientes/{dni}/incidencias} (CdU8). El tipo llega como texto para poder
 * responder con un mensaje claro si no es uno de los admitidos.
 *
 * @param idCita código de la cita, opcional salvo para el tipo CITA
 */
public record DatosIncidencia(String tipo, String descripcion, String idCita) {
}
