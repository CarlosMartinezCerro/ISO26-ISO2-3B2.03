package es.uclm.esi.iso2.radiodiagnostico.cita;

public interface ClienteCambioCitas {

    ResultadoCambioCita solicitarCambio(String idCita, DatosCambioCita datos);
}
