package es.uclm.esi.iso2.radiodiagnostico.encuesta;

/** Respuestas del paciente a la encuesta del CdU9, tal como las envía el cliente. */
public record DatosEncuesta(String idCita, String dniPaciente, Integer atencion, Integer puntualidad,
                            Integer instalaciones, Integer informacion, String comentario) {
}
