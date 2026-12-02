
package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CitaRepositorio {

    void guardar(Cita cita);

    Optional<Cita> buscarPorSolicitud(String idSolicitud);

    Optional<Cita> buscarPorId(String id);

    /** Sustituye la cita con el mismo id por la versión recibida. */
    void actualizar(Cita cita);

    /**
     * Registra la realización y cambia la cita a REALIZADA en una única operación persistente.
     * Devuelve false si la cita ya no existe o su estado ya no permite realizarla.
     */
    boolean registrarRealizacion(Cita citaRealizada, RealizacionPrueba realizacion);

    Optional<RealizacionPrueba> buscarRealizacionPorCita(String idCita);

    /** Indica si la sala está ocupada a esa hora. Las citas canceladas (CdU27) no la ocupan. */
    boolean existeCitaEn(String sala, LocalDateTime fechaHora);

    List<Cita> buscarPorDniPaciente(String dniPaciente);
}
