package es.uclm.esi.iso2.radiodiagnostico.paciente;

/**
 * CdU23: respuesta de consultar y de modificar un paciente.
 *
 * @param correcto     true si la operación se ha hecho
 * @param noEncontrado true si no existe ningún paciente con ese DNI (la ruta responde 404)
 * @param mensaje      texto para mostrar al usuario
 * @param paciente     los datos del paciente si la operación es correcta; si no, null
 */
public record ResultadoPaciente(boolean correcto, boolean noEncontrado, String mensaje, Paciente paciente) {
}
