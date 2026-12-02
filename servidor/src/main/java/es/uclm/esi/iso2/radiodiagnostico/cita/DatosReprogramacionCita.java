package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.time.LocalDateTime;

/** Cuerpo de la petición del CdU26: la nueva fecha y el motivo del cambio (el id va en la URL). */
public record DatosReprogramacionCita(LocalDateTime nuevaFechaHora, String motivo) {
}
