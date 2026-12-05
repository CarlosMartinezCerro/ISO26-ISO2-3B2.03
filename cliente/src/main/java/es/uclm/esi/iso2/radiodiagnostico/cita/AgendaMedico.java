package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.time.LocalDate;
import java.time.LocalTime;

/** Agenda de un médico para un día, tal como la devuelve el servidor (CdU28). */
public record AgendaMedico(String dniMedico, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin,
                           String sala) {
}
