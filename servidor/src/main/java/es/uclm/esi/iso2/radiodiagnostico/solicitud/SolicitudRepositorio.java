package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import java.util.List;
import java.util.Map;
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

    int contar();

    Map<PrioridadSolicitud, Integer> contarPorPrioridad();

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

    /**
     * CdU30: cambia la prioridad solo si la solicitud sigue PENDIENTE y con la prioridad que se leyó.
     * Así no se pisa lo que otra operación haya hecho entretanto, por ejemplo citarla (PX-1).
     * Las implementaciones reales lo hacen en una sola operación; esta versión es para los dobles.
     *
     * @return false si la solicitud no existe, ya no está PENDIENTE o su prioridad ya no es la esperada
     */
    default boolean cambiarPrioridadPendiente(String id, PrioridadSolicitud prioridadEsperada,
                                              PrioridadSolicitud nuevaPrioridad) {
        Optional<SolicitudPrueba> solicitud = buscarPorId(id);
        if (solicitud.isEmpty() || solicitud.get().estado() != EstadoSolicitud.PENDIENTE
                || solicitud.get().prioridad() != prioridadEsperada) {
            return false;
        }
        guardar(solicitud.get().conPrioridad(nuevaPrioridad));
        return true;
    }
}
