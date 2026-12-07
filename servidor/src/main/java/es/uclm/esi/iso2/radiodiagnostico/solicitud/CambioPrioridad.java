package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import java.time.LocalDateTime;

/**
 * Registro de un cambio de prioridad hecho por el personal administrativo (CdU30), como
 * {@code Cancelacion} en el CdU27.
 */
public record CambioPrioridad(String idSolicitud, PrioridadSolicitud prioridadAnterior,
                              PrioridadSolicitud prioridadNueva, String motivo, LocalDateTime fechaCambio) {
}
