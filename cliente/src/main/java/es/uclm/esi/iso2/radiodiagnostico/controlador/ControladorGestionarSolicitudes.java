package es.uclm.esi.iso2.radiodiagnostico.controlador;

public interface ControladorGestionarSolicitudes {
    void cancelarSolicitud(String dniMedico, String idSolicitud, String estado);

    void cancelarRepeticionSeguimiento(String dniMedico, String idSeguimiento,
                                       String idRepeticion, String estado);
}
