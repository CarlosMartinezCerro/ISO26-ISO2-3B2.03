package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import java.util.List;

/**
 * Contrato del servidor para el CdU30 · Gestionar prioridades (RF-21). Lo usa el personal administrativo.
 * Solo gestiona las solicitudes diagnósticas (CdU12); las de seguimiento siguen en el CdU29.
 */
public interface ServicioGestionPrioridades {

    /**
     * Solicitudes PENDIENTES de cita ordenadas por prioridad (URGENTE, PREFERENTE, ORDINARIO) y, con la
     * misma prioridad, por antigüedad: primero la más antigua y al final las que no tienen fecha.
     *
     * @param prioridad solo las de esa prioridad, o todas si es null
     */
    List<SolicitudPrueba> consultarPendientes(PrioridadSolicitud prioridad);

    /**
     * Cambia la prioridad de una solicitud PENDIENTE y registra el cambio con su motivo y la fecha.
     * Si no se puede registrar el cambio, la solicitud se queda con su prioridad (todo o nada).
     *
     * @throws DatosPrioridadInvalidosException si falta el id, la prioridad o el motivo, el motivo pasa
     *         de {@value ServicioGestionPrioridadesImpl#LONGITUD_MAXIMA_MOTIVO} caracteres o la prioridad
     *         es la que ya tiene
     * @throws SolicitudNoEncontradaException si no existe la solicitud
     * @throws es.uclm.esi.iso2.radiodiagnostico.cita.SolicitudNoPendienteException si la solicitud no
     *         está PENDIENTE (ya está citada o cancelada)
     */
    SolicitudPrueba cambiarPrioridad(String idSolicitud, PrioridadSolicitud nuevaPrioridad, String motivo);
}
