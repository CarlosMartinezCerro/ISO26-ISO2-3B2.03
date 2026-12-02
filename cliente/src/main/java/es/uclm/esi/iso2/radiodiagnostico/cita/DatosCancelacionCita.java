package es.uclm.esi.iso2.radiodiagnostico.cita;

/** Datos que el personal administrativo introduce para cancelar una cita (CdU27). */
public record DatosCancelacionCita(String idCita, String motivo) {
}
