package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.time.LocalDateTime;

/** Registro de una cita cancelada (CdU27): qué cita, por qué y cuándo se canceló. */
public record Cancelacion(Cita cita, String motivo, LocalDateTime fechaCancelacion) {
}
