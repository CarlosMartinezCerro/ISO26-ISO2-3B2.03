package es.uclm.esi.iso2.radiodiagnostico.configuracion;

import java.time.LocalTime;

/** Horario de citación recibido del servidor (CdU33). */
public record HorarioCitacion(LocalTime apertura, LocalTime cierre, int duracionMinutos) {
}
