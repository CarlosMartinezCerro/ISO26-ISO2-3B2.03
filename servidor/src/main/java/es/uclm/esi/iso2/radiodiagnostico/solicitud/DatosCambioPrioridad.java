package es.uclm.esi.iso2.radiodiagnostico.solicitud;

/** Cuerpo de la petición del CdU30: la nueva prioridad y el motivo (el id va en la URL). */
public record DatosCambioPrioridad(PrioridadSolicitud prioridad, String motivo) {
}
