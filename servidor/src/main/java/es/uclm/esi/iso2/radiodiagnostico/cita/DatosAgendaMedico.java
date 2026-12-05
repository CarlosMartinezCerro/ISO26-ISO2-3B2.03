package es.uclm.esi.iso2.radiodiagnostico.cita;

/**
 * Cuerpo de {@code PUT /medicos/{dniMedico}/agenda/{fecha}} (CdU28). Las horas llegan como texto
 * {@code HH:mm} para poder responder con un mensaje claro si vienen mal escritas.
 */
public record DatosAgendaMedico(String horaInicio, String horaFin, String sala) {
}
