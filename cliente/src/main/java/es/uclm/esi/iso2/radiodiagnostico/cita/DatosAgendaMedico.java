package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.time.LocalDate;

/** Datos que el administrativo escribe para guardar la agenda de un médico (CdU28). Las horas, en HH:mm. */
public record DatosAgendaMedico(String dniMedico, LocalDate fecha, String horaInicio, String horaFin,
                                String sala) {
}
