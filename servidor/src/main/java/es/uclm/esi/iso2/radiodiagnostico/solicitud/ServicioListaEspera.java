package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import java.util.List;

public interface ServicioListaEspera {

    List<ResumenSolicitud> cargarSolicitudPendientes();

    void setPrioridad(TipoSolicitud tipo, String idSolicitud, PrioridadSolicitud nuevaPrioridad);
}
