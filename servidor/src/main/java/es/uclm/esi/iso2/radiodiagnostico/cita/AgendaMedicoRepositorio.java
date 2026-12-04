package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Persistencia de las agendas de los médicos (CdU28). Clave: DNI del médico y fecha. */
public interface AgendaMedicoRepositorio {

    /** Guarda la agenda; si el médico ya tenía agenda ese día, la sustituye. */
    void guardar(AgendaMedico agenda);

    Optional<AgendaMedico> buscar(String dniMedico, LocalDate fecha);

    /** Todas las agendas de un día, de cualquier médico y sala. */
    List<AgendaMedico> buscarPorFecha(LocalDate fecha);

    /** @return true si había agenda y se ha eliminado */
    boolean eliminar(String dniMedico, LocalDate fecha);
}
