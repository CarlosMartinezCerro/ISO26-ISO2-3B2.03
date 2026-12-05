package es.uclm.esi.iso2.radiodiagnostico.cita;

/**
 * CdU4 · Cancelar cita (RF-02): el paciente cancela una de sus citas desde Consultar cita.
 *
 * <p>Comprueba que la cita es del paciente y la cancela con las mismas reglas que el CdU27 (D-016):
 * motivo obligatorio de hasta 200 caracteres, solo citas ASIGNADA o CONFIRMADA que no hayan pasado,
 * y la cita y su solicitud quedan CANCELADA con el motivo registrado.
 */
public interface ServicioCancelacionCitasPaciente {

    /**
     * @param idCita      código de la cita (obligatorio; se ignoran los espacios de los extremos)
     * @param dniPaciente DNI del paciente que cancela (obligatorio; sin distinguir mayúsculas)
     * @param motivo      motivo de la cancelación (obligatorio, como máximo 200 caracteres)
     * @return la cancelación registrada
     * @throws DatosCancelacionInvalidosException si falta un dato o el motivo es demasiado largo
     * @throws CitaNoEncontradaException          si la cita no existe o es de otro paciente
     * @throws CitaNoCancelableException          si la cita ya está cancelada, realizada o ha pasado
     */
    Cancelacion cancelarCita(String idCita, String dniPaciente, String motivo);
}
