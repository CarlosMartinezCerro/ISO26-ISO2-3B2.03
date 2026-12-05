package es.uclm.esi.iso2.radiodiagnostico.paciente;

/**
 * CdU23: respuesta del servidor al consultar o modificar un paciente.
 *
 * @param noEncontrado true si no existe ningún paciente con ese DNI
 * @param paciente     los datos del paciente si la operación es correcta; si no, null
 */
public record ResultadoPaciente(boolean correcto, boolean noEncontrado, String mensaje, DatosPaciente paciente) {
}
