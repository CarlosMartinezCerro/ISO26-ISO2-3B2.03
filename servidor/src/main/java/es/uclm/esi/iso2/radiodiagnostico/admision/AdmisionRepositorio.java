package es.uclm.esi.iso2.radiodiagnostico.admision;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Admisiones registradas en el CdU37 (D-030). */
public interface AdmisionRepositorio {

    /**
     * Guarda la admisión si su cita no tiene ya una. La comprobación y el guardado son una sola
     * operación, para que dos administrativos no admitan la misma cita a la vez (como el CdU30).
     *
     * @return true si se ha guardado; false si la cita ya tenía admisión
     */
    boolean guardarSiNoExiste(Admision admision);

    Optional<Admision> buscarPorCita(String idCita);

    /** Admisiones de las citas de ese día, en cualquier orden. */
    List<Admision> buscarPorFecha(LocalDate fecha);
}
