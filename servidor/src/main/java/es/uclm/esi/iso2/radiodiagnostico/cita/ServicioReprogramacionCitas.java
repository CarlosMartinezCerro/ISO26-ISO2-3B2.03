package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.time.LocalDateTime;
import java.util.List;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.CanalNotificacion;

/** Contrato del servidor para el CdU26 · Reprogramar cita (lo usa el personal administrativo). */
public interface ServicioReprogramacionCitas {

    /**
     * Busca citas por el código de la cita o por el DNI del paciente.
     *
     * @return las citas encontradas, o una lista vacía si no hay ninguna o el texto está vacío
     */
    List<Cita> buscarCitas(String idCitaODni);

    /**
     * Cambia la fecha de una cita en su misma sala. La cita vuelve a ASIGNADA para que el paciente
     * confirme la nueva fecha.
     *
     * @throws DatosReprogramacionInvalidosException si falta algún dato, la fecha ya ha pasado o es
     *         la que ya tenía la cita
     * @throws CitaNoEncontradaException si no existe la cita
     * @throws CitaNoReprogramableException si la cita no está ASIGNADA ni CONFIRMADA
     * @throws FueraDeHorarioException si la cita no cabe entera en el horario del servicio
     * @throws HuecoOcupadoException si otra cita ocupa la sala en ese intervalo
     */
    Cita reprogramar(String idCita, LocalDateTime nuevaFechaHora, String motivo);

    /** CdU6: reprograma primero y, solo si se guarda la cita, intenta notificar al paciente. */
    ResultadoReprogramacionConNotificacion reprogramarYNotificar(
            String idCita, LocalDateTime nuevaFechaHora, String motivo, CanalNotificacion canal);
}
