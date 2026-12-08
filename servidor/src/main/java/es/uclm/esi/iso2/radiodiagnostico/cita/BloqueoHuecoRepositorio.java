package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/** CdU31: huecos bloqueados de las agendas de los médicos (D-026). */
public interface BloqueoHuecoRepositorio {

    void guardar(BloqueoHueco bloqueo);

    Optional<BloqueoHueco> buscar(String dniMedico, LocalDate fecha, LocalTime horaInicio);

    /** @return los huecos bloqueados de la agenda de ese médico ese día */
    List<BloqueoHueco> buscarPorAgenda(String dniMedico, LocalDate fecha);

    boolean eliminar(String dniMedico, LocalDate fecha, LocalTime horaInicio);

    /** PX-3 del CdU28: si una cita en esa sala y a esa hora caería en un hueco bloqueado. */
    boolean existeBloqueo(String sala, LocalDateTime inicio, Duration duracion);
}
