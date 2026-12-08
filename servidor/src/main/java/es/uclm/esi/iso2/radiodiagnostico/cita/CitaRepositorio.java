
package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface CitaRepositorio {

    void guardar(Cita cita);

    Optional<Cita> buscarPorSolicitud(String idSolicitud);

    Optional<Cita> buscarPorId(String id);

    /**
     * Sustituye la cita con el mismo id por la versión recibida. El historial de reprogramaciones
     * (motivo y contador, CdU26) no se pierde si la versión recibida no lo trae, como ocurre
     * cuando otro caso de uso crea la cita con el constructor de 7 parámetros.
     */
    void actualizar(Cita cita);

    /**
     * Registra la realización y cambia la cita a REALIZADA en una única operación persistente.
     * Devuelve false si la cita ya no existe o su estado ya no permite realizarla.
     */
    boolean registrarRealizacion(Cita citaRealizada, RealizacionPrueba realizacion);

    Optional<RealizacionPrueba> buscarRealizacionPorCita(String idCita);

    /** Indica si la sala está ocupada a esa hora. Las citas canceladas (CdU27) no la ocupan. */
    boolean existeCitaEn(String sala, LocalDateTime fechaHora);

    /**
     * Indica si otra cita de la sala se solapa con el intervalo [inicio, inicio + duracion),
     * suponiendo que todas las citas duran lo mismo (CdU26).
     *
     * @param idCitaExcluida cita que no cuenta como conflicto (la que se está reprogramando)
     */
    boolean existeSolapamiento(String sala, LocalDateTime inicio, Duration duracion, String idCitaExcluida);

    List<Cita> buscarPorDniPaciente(String dniPaciente);

    /**
     * Citas de cualquier estado cuyo día está entre las dos fechas, ambas incluidas (CdU14).
     * No garantiza ningún orden.
     */
    List<Cita> buscarEntreFechas(LocalDate desde, LocalDate hasta);

    int contar();

    Map<EstadoCita, Integer> contarPorEstado();
}
