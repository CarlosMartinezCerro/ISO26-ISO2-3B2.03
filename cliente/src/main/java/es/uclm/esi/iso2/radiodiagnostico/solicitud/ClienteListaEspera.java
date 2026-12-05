package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import java.util.List;

public interface ClienteListaEspera {

    List<ResumenSolicitud> cargarSolicitudPendientes();

    ResultadoSetPrioridad setPrioridad(TipoSolicitud tipo, String idSolicitud,
                                       PrioridadSolicitud nuevaPrioridad);
}
