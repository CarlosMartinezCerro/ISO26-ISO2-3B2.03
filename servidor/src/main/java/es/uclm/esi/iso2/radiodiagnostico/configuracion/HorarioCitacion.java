package es.uclm.esi.iso2.radiodiagnostico.configuracion;

import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import java.time.Duration;
import java.time.LocalTime;

/**
 * Horario del servicio y duración de las citas (CdU33, D-026). Lo leen la reprogramación de citas
 * (CdU26) y las agendas de los médicos (CdU28).
 *
 * @param apertura        hora a partir de la cual puede empezar una cita
 * @param cierre          hora a la que tiene que haber terminado cualquier cita
 * @param duracionMinutos lo que dura cualquier cita
 */
public record HorarioCitacion(LocalTime apertura, LocalTime cierre, int duracionMinutos) {

    /** Los valores que había antes del CdU33, fijados en {@link Cita}. */
    public static final HorarioCitacion POR_DEFECTO = new HorarioCitacion(Cita.HORA_APERTURA, Cita.HORA_CIERRE,
            (int) Cita.DURACION.toMinutes());

    public Duration duracion() {
        return Duration.ofMinutes(duracionMinutos);
    }

    /** Texto para los mensajes: «08:00-20:00, citas de 30 minutos». */
    public String describir() {
        return apertura + "-" + cierre + ", citas de " + duracionMinutos + " minutos";
    }
}
