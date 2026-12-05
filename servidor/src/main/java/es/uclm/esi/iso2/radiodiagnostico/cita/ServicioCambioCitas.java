package es.uclm.esi.iso2.radiodiagnostico.cita;

public interface ServicioCambioCitas {

    SolicitudCambioCita solicitarCambio(String idCita, String dniPaciente, DatosCambioCita datos);
}
