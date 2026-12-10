package es.uclm.esi.iso2.radiodiagnostico.admision;

import java.time.LocalDateTime;

/** Admisión de un paciente a su cita, tal como la devuelve el servidor en el CdU37 (D-030). */
public record Admision(String idCita, String dniPaciente, String tipoPrueba, String sala,
                       LocalDateTime fechaHoraCita, LocalDateTime fechaHoraLlegada, String numeroEpisodio) {
}
