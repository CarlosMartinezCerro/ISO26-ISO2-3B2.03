package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class SolicitudRepositorioEnMemoria implements SolicitudRepositorio {

    private final Map<String, SolicitudPrueba> solicitudes = new LinkedHashMap<>();

    @Override
    public synchronized Optional<SolicitudPrueba> buscarPorId(String id) {
        return Optional.ofNullable(solicitudes.get(id));
    }

    @Override
    public synchronized List<SolicitudPrueba> buscarPorEstado(EstadoSolicitud estado) {
        return solicitudes.values().stream()
                .filter(solicitud -> solicitud.estado() == estado)
                .toList();
    }

    @Override
    public synchronized List<SolicitudPrueba> buscarPorPaciente(String dniPaciente) {
        return solicitudes.values().stream()
                .filter(solicitud -> solicitud.dniPaciente().equalsIgnoreCase(dniPaciente))
                .toList();
    }

    @Override
    public synchronized List<SolicitudPrueba> buscarPorMedico(String dniMedico) {
        return solicitudes.values().stream()
                .filter(solicitud -> solicitud.dniMedico() != null
                        && solicitud.dniMedico().equalsIgnoreCase(dniMedico))
                .toList();
    }

    @Override
    public synchronized void guardar(SolicitudPrueba solicitud) {
        solicitudes.put(solicitud.id(), solicitud);
    }

    @Override
    public synchronized boolean cancelarPendiente(String id, String dniMedico) {
        SolicitudPrueba solicitud = solicitudes.get(id);
        if (solicitud == null || solicitud.estado() != EstadoSolicitud.PENDIENTE
                || solicitud.dniMedico() == null
                || !solicitud.dniMedico().equalsIgnoreCase(dniMedico)) {
            return false;
        }
        solicitudes.put(id, solicitud.conEstado(EstadoSolicitud.CANCELADA));
        return true;
    }

    /** CdU30 (PX-1): comprueba y cambia en un solo paso, sin que otra operación pueda colarse en medio. */
    @Override
    public synchronized boolean cambiarPrioridadPendiente(String id, PrioridadSolicitud prioridadEsperada,
                                                          PrioridadSolicitud nuevaPrioridad) {
        SolicitudPrueba solicitud = solicitudes.get(id);
        if (solicitud == null || solicitud.estado() != EstadoSolicitud.PENDIENTE
                || solicitud.prioridad() != prioridadEsperada) {
            return false;
        }
        solicitudes.put(id, solicitud.conPrioridad(nuevaPrioridad));
        return true;
    }
}
