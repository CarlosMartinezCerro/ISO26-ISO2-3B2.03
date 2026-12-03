package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.ServicioGestionSolicitudes;
import java.util.Objects;

public class ControladorGestionSolicitudes {
    private final ServicioGestionSolicitudes servicio;

    public ControladorGestionSolicitudes(ServicioGestionSolicitudes servicio) {
        this.servicio = Objects.requireNonNull(servicio);
    }

    public void cancelarSolicitud(String dniMedico, String idSolicitud) {
        servicio.cancelarSolicitud(dniMedico, idSolicitud);
    }

    public void cancelarRepeticionSeguimiento(String dniMedico, String idSeguimiento,
                                               String idRepeticion) {
        servicio.cancelarRepeticionSeguimiento(dniMedico, idSeguimiento, idRepeticion);
    }
}
