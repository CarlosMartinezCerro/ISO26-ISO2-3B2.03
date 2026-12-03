package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ResumenSolicitud;
import java.util.List;

public interface VistaGestionarListaEspera {

    void mostrarSolicitudes(List<ResumenSolicitud> solicitudes);

    ResumenSolicitud obtenerSolicitudSeleccionada();

    PrioridadSolicitud obtenerPrioridadSeleccionada();

    void mostrarPrioridad(PrioridadSolicitud prioridad);

    void establecerEnviando(boolean enviando);

    void mostrarExito(String mensaje);

    void mostrarError(String mensaje);
}
