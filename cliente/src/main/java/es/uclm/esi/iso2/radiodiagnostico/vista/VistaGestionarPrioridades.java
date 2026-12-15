package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.DatosCambioPrioridad;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudPrueba;
import java.util.List;

/** Lo que el controlador necesita de cualquier vista del CdU30 (escritorio, web...). */
public interface VistaGestionarPrioridades {

    /** @return la prioridad elegida para filtrar (URGENTE, PREFERENTE u ORDINARIO), o null para todas */
    String obtenerFiltro();

    void mostrarSolicitudes(List<SolicitudPrueba> solicitudes);

    /** @return la solicitud seleccionada, la nueva prioridad y el motivo recortado, o null si falta alguno */
    DatosCambioPrioridad obtenerDatosCambio();

    void mostrarMensaje(String mensaje);

    void mostrarExito(String mensaje);

    void mostrarError(String mensaje);
}
