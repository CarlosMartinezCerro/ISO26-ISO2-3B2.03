package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.time.LocalDateTime;

public record DatosReprogramacionCita(String idCita, LocalDateTime nuevaFechaHora, String motivo) {
}
