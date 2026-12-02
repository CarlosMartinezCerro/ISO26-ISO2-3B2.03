package es.uclm.esi.iso2.radiodiagnostico.cita;

/** Cuerpo de la petición del CdU27: el motivo de la cancelación (el id de la cita va en la URL). */
public record DatosCancelacionCita(String idCita, String motivo) {
}
