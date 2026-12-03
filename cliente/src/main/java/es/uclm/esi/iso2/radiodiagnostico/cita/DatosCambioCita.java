package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.time.LocalDateTime;

public record DatosCambioCita(String dniPaciente, LocalDateTime fechaHoraPropuesta, String motivo) {
}
