package es.uclm.esi.iso2.radiodiagnostico.solicitud;

public interface ServicioGestionSolicitudes {
    void cancelarSolicitud(String dniMedico, String idSolicitud);

    void cancelarRepeticionSeguimiento(String dniMedico, String idSeguimiento, String idRepeticion);
}
