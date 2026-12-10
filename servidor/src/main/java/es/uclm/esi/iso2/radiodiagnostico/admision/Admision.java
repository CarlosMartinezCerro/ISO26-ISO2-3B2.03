package es.uclm.esi.iso2.radiodiagnostico.admision;

import java.time.LocalDateTime;

/**
 * CdU37 · Registrar admisión: llegada de un paciente a su cita, registrada por el personal
 * administrativo y comunicada al sistema de admisión del hospital (RF-27, D-030).
 *
 * @param idCita         cita a la que llega el paciente (CdU25)
 * @param dniPaciente    DNI del paciente, sin espacios y en mayúsculas (CdU22)
 * @param tipoPrueba     prueba de la cita
 * @param sala           sala de la cita
 * @param fechaHoraCita  día y hora de la cita
 * @param fechaHoraLlegada momento en que se registra la admisión
 * @param numeroEpisodio número que devuelve el sistema de admisión del hospital
 */
public record Admision(String idCita, String dniPaciente, String tipoPrueba, String sala,
                       LocalDateTime fechaHoraCita, LocalDateTime fechaHoraLlegada, String numeroEpisodio) {
}
