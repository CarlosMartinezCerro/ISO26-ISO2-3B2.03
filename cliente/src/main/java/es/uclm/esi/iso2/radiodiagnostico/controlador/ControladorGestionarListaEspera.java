package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.ResumenSolicitud;

public interface ControladorGestionarListaEspera {

    void cargarSolicitudPendientes();

    void seleccionarSolicitud(ResumenSolicitud solicitud);

    void setPrioridad();
}
