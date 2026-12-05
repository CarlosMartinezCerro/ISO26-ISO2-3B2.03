package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import java.util.List;

/** Registro de los cambios de prioridad (CdU30). */
public interface CambioPrioridadRepositorio {

    void guardar(CambioPrioridad cambio);

    /** Cambios de la solicitud, del más antiguo al más reciente. */
    List<CambioPrioridad> buscarPorSolicitud(String idSolicitud);
}
