package es.uclm.esi.iso2.radiodiagnostico.encuesta;

/**
 * Cuerpo JSON de {@code POST /citas/{idCita}/encuesta} (CdU9). El código de la cita va en la ruta.
 * Las valoraciones son {@code Integer} para distinguir una pregunta sin responder ({@code null}).
 */
public record DatosEncuesta(String dniPaciente, Integer atencion, Integer puntualidad, Integer instalaciones,
                            Integer informacion, String comentario) {
}
