package es.uclm.esi.iso2.radiodiagnostico.solicitud;

public interface ClienteGestionSolicitudes {
    ResultadoGestionSolicitudes cancelarSolicitud(String dniMedico, String idSolicitud);

    ResultadoGestionSolicitudes cancelarRepeticionSeguimiento(
            String dniMedico, String idSeguimiento, String idRepeticion);
}
