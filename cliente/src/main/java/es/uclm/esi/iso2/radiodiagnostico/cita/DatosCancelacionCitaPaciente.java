package es.uclm.esi.iso2.radiodiagnostico.cita;

/** Datos que el paciente escribe para cancelar una de sus citas (CdU4). */
public record DatosCancelacionCitaPaciente(String idCita, String dniPaciente, String motivo) {
}
