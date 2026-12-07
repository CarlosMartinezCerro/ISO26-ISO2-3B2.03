package es.uclm.esi.iso2.radiodiagnostico.cita;

/** Resultado observable del aviso asociado a una reprogramación. */
public enum EstadoNotificacionReprogramacion {
    /** La reprogramación fue rechazada y no se intentó notificar. */
    NO_APLICA,
    /** El servicio genérico confirmó el envío y guardó el aviso en el historial. */
    ENVIADA,
    /** Se sabe que el aviso no se entregó. */
    NO_ENVIADA,
    /** No se pudo confirmar el resultado del envío ni registrar el aviso. */
    NO_CONFIRMADA
}
