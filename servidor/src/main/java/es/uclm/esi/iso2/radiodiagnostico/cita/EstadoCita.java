package es.uclm.esi.iso2.radiodiagnostico.cita;

/** Estado de una cita. CdU2 (confirmar), CdU20 (realizar) y CdU27 (cancelar) añaden transiciones. */
public enum EstadoCita {
    ASIGNADA,
    CONFIRMADA,
    /** Prueba realizada (CdU20). */
    REALIZADA,
    /** Cancelada por el personal administrativo (CdU27). No se borra: cuenta para los informes. */
    CANCELADA
}
