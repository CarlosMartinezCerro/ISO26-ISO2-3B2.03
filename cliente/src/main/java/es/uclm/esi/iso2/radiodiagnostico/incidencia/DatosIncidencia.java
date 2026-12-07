package es.uclm.esi.iso2.radiodiagnostico.incidencia;

/** Lo que escribe el paciente para comunicar una incidencia (CdU8). {@code idCita} es opcional. */
public record DatosIncidencia(String dniPaciente, String tipo, String descripcion, String idCita) {
}
