package es.uclm.esi.iso2.radiodiagnostico.cita;

/** Contrato del servidor para el CdU27 · Cancelar cita solicitada (lo usa el personal administrativo). */
public interface ServicioCancelacionCitas {

    /** Longitud máxima del motivo de la cancelación. */
    int LONGITUD_MAXIMA_MOTIVO = 200;

    /**
     * Cancela una cita ASIGNADA o CONFIRMADA que todavía no ha pasado. La cita pasa a CANCELADA,
     * su solicitud también pasa a CANCELADA y se registra el motivo (D-016).
     *
     * @throws DatosCancelacionInvalidosException si falta el código de la cita o el motivo,
     *         o el motivo supera {@link #LONGITUD_MAXIMA_MOTIVO} caracteres
     * @throws CitaNoEncontradaException si la cita no existe
     * @throws CitaNoCancelableException si la cita ya está cancelada, ya se ha realizado o ya ha pasado
     * @throws IllegalStateException si falla un repositorio; en ese caso no se cambia nada
     */
    Cancelacion cancelarCita(String idCita, String motivo);
}
