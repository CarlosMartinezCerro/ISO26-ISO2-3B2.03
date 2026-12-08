package es.uclm.esi.iso2.radiodiagnostico.cita;

/** CdU31: estado de un tramo de la agenda de un médico (D-026). */
public enum EstadoHueco {
    /** Sin cita ni bloqueo: se puede asignar una cita. */
    LIBRE,
    /** Tiene una cita que no está cancelada. */
    OCUPADO,
    /** Bloqueado por el personal administrativo: no se pueden asignar citas. */
    BLOQUEADO
}
