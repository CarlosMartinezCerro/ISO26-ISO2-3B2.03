package es.uclm.esi.iso2.radiodiagnostico.incidencia;

import java.time.LocalDateTime;

/** Incidencia tal como la devuelve el servidor (CdU8). {@code idCita} puede ser null. */
public record Incidencia(String id, String dniPaciente, String tipo, String descripcion, String idCita,
                         LocalDateTime fechaHora, String estado) {
}
