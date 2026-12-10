package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Agenda de un médico para un día (CdU28, D-021): la franja en la que pasa consulta y la sala.
 * Un médico tiene como mucho una agenda por día.
 */
public record AgendaMedico(String dniMedico, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin,
                           String sala) {

    /** Una cita está dentro de la agenda si es del mismo día y sala y empieza y termina dentro de la franja. */
    public boolean contiene(Cita cita) {
        return contiene(cita, Cita.DURACION);
    }

    /** Como {@link #contiene(Cita)}, con la duración de las citas configurada (CdU33, D-026). */
    public boolean contiene(Cita cita, Duration duracion) {
        if (cita == null || cita.fechaHora() == null || cita.sala() == null
                || !cita.fechaHora().toLocalDate().equals(fecha) || !cita.sala().equalsIgnoreCase(sala)) {
            return false;
        }
        LocalTime inicioCita = cita.fechaHora().toLocalTime();
        // Se compara con LocalDateTime para que una cita que empiece a las 23:45 no "dé la vuelta" al día.
        LocalDateTime finCita = cita.fechaHora().plus(duracion);
        return !inicioCita.isBefore(horaInicio) && !finCita.isAfter(fecha.atTime(horaFin));
    }

    /** Dos agendas se solapan si son del mismo día y sala y sus franjas se pisan (tocarse no es solaparse). */
    public boolean seSolapaCon(AgendaMedico otra) {
        return otra != null && fecha.equals(otra.fecha()) && sala.equalsIgnoreCase(otra.sala())
                && horaInicio.isBefore(otra.horaFin()) && otra.horaInicio().isBefore(horaFin);
    }
}
