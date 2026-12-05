package es.uclm.esi.iso2.radiodiagnostico.cita;

/** Registro de realización asociado a una cita; las incidencias son opcionales. */
public record RealizacionPrueba(String idCita, String incidencias) {
}
