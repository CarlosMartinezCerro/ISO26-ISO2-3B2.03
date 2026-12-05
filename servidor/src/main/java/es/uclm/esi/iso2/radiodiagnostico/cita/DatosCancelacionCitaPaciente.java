package es.uclm.esi.iso2.radiodiagnostico.cita;

/**
 * Cuerpo JSON de la petición del CdU4 ({@code POST /citas/{idCita}/cancelacion-paciente}).
 * El código de la cita va en la ruta.
 */
public record DatosCancelacionCitaPaciente(String dniPaciente, String motivo) {
}
