package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import java.util.List;
import java.util.Optional;

public interface SolicitudRepositorio {

    Optional<SolicitudPrueba> buscarPorId(String id);

    List<SolicitudPrueba> buscarPorEstado(EstadoSolicitud estado);

    List<SolicitudPrueba> buscarPorPaciente(String dniPaciente);

    default List<SolicitudPrueba> buscarPorMedico(String dniMedico) {
        return List.of();
    }

    /** Guarda la solicitud, sustituyendo la que tenga el mismo id. */
    void guardar(SolicitudPrueba solicitud);

    /** Cambia atómicamente a CANCELADA solo si el propietario coincide y sigue PENDIENTE. */
    default boolean cancelarPendiente(String id, String dniMedico) {
        Optional<SolicitudPrueba> solicitud = buscarPorId(id);
        if (solicitud.isEmpty() || solicitud.get().estado() != EstadoSolicitud.PENDIENTE
                || solicitud.get().dniMedico() == null
                || !solicitud.get().dniMedico().equalsIgnoreCase(dniMedico)) {
            return false;
        }
        guardar(solicitud.get().conEstado(EstadoSolicitud.CANCELADA));
        return true;
    }
}
