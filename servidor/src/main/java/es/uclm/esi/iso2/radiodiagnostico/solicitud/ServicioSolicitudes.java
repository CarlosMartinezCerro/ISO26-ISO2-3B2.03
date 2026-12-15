package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import java.util.List;
import java.util.Map;

public interface ServicioSolicitudes {

    List<String> listarPruebasDisponibles();

    SolicitudPrueba solicitar(String dniPaciente, DatosSolicitudPrueba datos);

    List<SolicitudPrueba> listarSolicitudesPendientes();

    SolicitudPrueba setPrioridad(String idSolicitud, PrioridadSolicitud nuevaPrioridad);

    int getNumSolicitudes();

    Map<PrioridadSolicitud, Integer> getPrioridadSolicitudes();
}
