package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * CdU31: un hueco de la agenda de un médico que el personal administrativo ha bloqueado (D-028).
 * Se guarda la sala de la agenda para que el CdU25 y el CdU26 no asignen citas en él (PX-3 del CdU28).
 */
public record BloqueoHueco(String dniMedico, LocalDate fecha, LocalTime horaInicio, String sala, String motivo) {

    /** @return si una cita en esa sala, a esa hora y con esa duración se solapa con el hueco bloqueado */
    public boolean seSolapaCon(String salaCita, LocalDateTime inicio, Duration duracion) {
        if (salaCita == null || inicio == null || duracion == null || !sala.equalsIgnoreCase(salaCita.trim())) {
            return false;
        }
        LocalDateTime inicioBloqueo = fecha.atTime(horaInicio);
        LocalDateTime finBloqueo = inicioBloqueo.plus(Cita.DURACION);
        return inicio.isBefore(finBloqueo) && inicioBloqueo.isBefore(inicio.plus(duracion));
    }
}
