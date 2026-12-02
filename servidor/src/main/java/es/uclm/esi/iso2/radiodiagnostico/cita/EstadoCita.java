package es.uclm.esi.iso2.radiodiagnostico.cita;

/** Estado de una cita. CdU2 (confirmar) y CdU27 (cancelar) añaden transiciones. */
public enum EstadoCita {
    ASIGNADA,
    CONFIRMADA,
    /** Cancelada por el personal administrativo (CdU27). No se borra: cuenta para los informes. */
    CANCELADA
}
