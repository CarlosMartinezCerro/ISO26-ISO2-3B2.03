package es.uclm.esi.iso2.radiodiagnostico.incidencia;

import java.time.LocalDateTime;

/**
 * Incidencia comunicada por un paciente (CdU8, D-023).
 *
 * @param idCita código de la cita a la que se refiere, o {@code null} si no se refiere a ninguna
 */
public record Incidencia(String id, String dniPaciente, TipoIncidencia tipo, String descripcion,
                         String idCita, LocalDateTime fechaHora, EstadoIncidencia estado) {
}
