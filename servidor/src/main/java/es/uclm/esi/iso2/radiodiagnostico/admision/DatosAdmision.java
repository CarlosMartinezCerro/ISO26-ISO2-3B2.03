package es.uclm.esi.iso2.radiodiagnostico.admision;

/** Cuerpo del {@code POST /admisiones} del CdU37: {"idCita","dniPaciente"}. */
public record DatosAdmision(String idCita, String dniPaciente) {
}
