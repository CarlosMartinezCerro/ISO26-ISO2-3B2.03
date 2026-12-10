package es.uclm.esi.iso2.radiodiagnostico.cita;

import es.uclm.esi.iso2.radiodiagnostico.configuracion.HorarioCitacion;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.ParametrosSistema;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.CanalNotificacion;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.NotificacionInvalidaException;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.PacienteNoEncontradoException;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.PasarelaNoDisponibleException;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.ServicioNotificacionCita;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public class ServicioReprogramacionCitasImpl implements ServicioReprogramacionCitas {

    /** Lista blanca: cualquier otro estado que se añada queda rechazado. */
    private static final Set<EstadoCita> ESTADOS_REPROGRAMABLES =
            Set.of(EstadoCita.ASIGNADA, EstadoCita.CONFIRMADA);

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final CitaRepositorio citas;
    private final Clock reloj;
    private final ServicioNotificacionCita notificacion;
    private final ParametrosSistema parametros;
    /** CdU31 (D-028): huecos bloqueados a los que no se mueven citas (PX-3 del CdU28). */
    private final BloqueoHuecoRepositorio bloqueos;

    public ServicioReprogramacionCitasImpl(CitaRepositorio citas) {
        this(citas, Clock.systemDefaultZone(), null);
    }

    /** El reloj se inyecta para poder probar la regla de "fecha futura". */
    public ServicioReprogramacionCitasImpl(CitaRepositorio citas, Clock reloj) {
        this(citas, reloj, null);
    }

    /** Con el horario por defecto, el que había antes del CdU33. */
    public ServicioReprogramacionCitasImpl(
            CitaRepositorio citas, Clock reloj, ServicioNotificacionCita notificacion) {
        this(citas, reloj, notificacion, ParametrosSistema.POR_DEFECTO);
    }

    /** CdU33 (D-026): el horario y la duración de las citas se leen de los parámetros configurados. */
    public ServicioReprogramacionCitasImpl(CitaRepositorio citas, Clock reloj,
                                           ServicioNotificacionCita notificacion, ParametrosSistema parametros) {
        this(citas, reloj, notificacion, parametros, new BloqueoHuecoRepositorioEnMemoria());
    }

    /** CdU31: con los huecos bloqueados del servicio de huecos, para no mover citas a ellos. */
    public ServicioReprogramacionCitasImpl(CitaRepositorio citas, Clock reloj,
            ServicioNotificacionCita notificacion, BloqueoHuecoRepositorio bloqueos) {
        this(citas, reloj, notificacion, ParametrosSistema.POR_DEFECTO, bloqueos);
    }

    /** CdU33 y CdU31: con los parámetros configurados y los huecos bloqueados. */
    public ServicioReprogramacionCitasImpl(CitaRepositorio citas, Clock reloj, ServicioNotificacionCita notificacion,
                                           ParametrosSistema parametros, BloqueoHuecoRepositorio bloqueos) {
        this.citas = Objects.requireNonNull(citas, "El repositorio de citas es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
        this.notificacion = notificacion;
        this.parametros = Objects.requireNonNull(parametros, "Los parámetros son obligatorios");
        this.bloqueos = Objects.requireNonNull(bloqueos, "El repositorio de bloqueos es obligatorio");
    }

    @Override
    public List<Cita> buscarCitas(String idCitaODni) {
        if (idCitaODni == null || idCitaODni.isBlank()) {
            return List.of();
        }
        String texto = idCitaODni.trim();
        Optional<Cita> porId = citas.buscarPorId(texto);
        return porId.isPresent() ? List.of(porId.get()) : buscarPorDni(texto);
    }

    @Override
    public Cita reprogramar(String idCita, LocalDateTime nuevaFechaHora, String motivo) {
        validarTexto(motivo, "motivo");
        validarTexto(idCita, "cita");
        if (nuevaFechaHora == null) {
            throw new DatosReprogramacionInvalidosException("El campo nuevaFechaHora es obligatorio.");
        }

        Cita cita = citas.buscarPorId(idCita)
                .orElseThrow(() -> new CitaNoEncontradaException("No existe la cita " + idCita + "."));
        if (!ESTADOS_REPROGRAMABLES.contains(cita.estado())) {
            throw new CitaNoReprogramableException("La cita " + idCita
                    + " no se puede reprogramar porque está " + cita.estado() + ".");
        }
        validarFecha(cita, nuevaFechaHora);
        // Se lee una sola vez, para validar el horario y el solape con los mismos valores (CdU33).
        HorarioCitacion horario = parametros.horario();
        validarHorario(nuevaFechaHora, horario);
        if (citas.existeSolapamiento(cita.sala(), nuevaFechaHora, horario.duracion(), cita.id())) {
            throw new HuecoOcupadoException("La sala " + cita.sala() + " ya está ocupada el "
                    + nuevaFechaHora.format(FORMATO_FECHA) + ".");
        }
        if (bloqueos.existeBloqueo(cita.sala(), nuevaFechaHora, horario.duracion())) {
            throw new HuecoBloqueadoException("La sala " + cita.sala() + " tiene un hueco bloqueado el "
                    + nuevaFechaHora.format(FORMATO_FECHA) + ".");
        }

        Cita reprogramada = cita.reprogramar(nuevaFechaHora, motivo.trim());
        citas.actualizar(reprogramada);
        return reprogramada;
    }

    @Override
    public ResultadoReprogramacionConNotificacion reprogramarYNotificar(
            String idCita, LocalDateTime nuevaFechaHora, String motivo, CanalNotificacion canal) {
        if (canal == null) {
            throw new DatosReprogramacionInvalidosException("El campo canal es obligatorio.");
        }
        if (notificacion == null) {
            throw new IllegalStateException("El servicio de notificación de citas no está configurado.");
        }

        Cita cita = reprogramar(idCita, nuevaFechaHora, motivo);
        try {
            notificacion.notificarCita(cita, canal);
            return new ResultadoReprogramacionConNotificacion(
                    cita, EstadoNotificacionReprogramacion.ENVIADA, null);
        } catch (NotificacionInvalidaException | PacienteNoEncontradoException | PasarelaNoDisponibleException e) {
            return new ResultadoReprogramacionConNotificacion(
                    cita, EstadoNotificacionReprogramacion.NO_ENVIADA, e.getMessage());
        } catch (IllegalStateException e) {
            // El envío puede haber ocurrido antes del fallo al guardar el historial: no afirmar que no llegó.
            return new ResultadoReprogramacionConNotificacion(
                    cita, EstadoNotificacionReprogramacion.NO_CONFIRMADA,
                    "No se pudo confirmar ni registrar la notificación.");
        }
    }

    /** Los DNI se guardan en mayúsculas al dar de alta al paciente (CdU22). */
    private List<Cita> buscarPorDni(String dni) {
        List<Cita> encontradas = citas.buscarPorDniPaciente(dni);
        return encontradas.isEmpty()
                ? citas.buscarPorDniPaciente(dni.toUpperCase(Locale.ROOT))
                : encontradas;
    }

    private void validarFecha(Cita cita, LocalDateTime nuevaFechaHora) {
        if (!nuevaFechaHora.isAfter(LocalDateTime.now(reloj))) {
            throw new DatosReprogramacionInvalidosException("La nueva fecha debe ser una fecha futura.");
        }
        if (nuevaFechaHora.equals(cita.fechaHora())) {
            throw new DatosReprogramacionInvalidosException(
                    "La nueva fecha debe ser distinta de la que ya tiene la cita.");
        }
    }

    /**
     * Solo compara horas: no suma la duración a la fecha, que con fechas extremas se desbordaría
     * (PX-5). La última hora de inicio es la de cierre menos la duración.
     */
    private void validarHorario(LocalDateTime inicio, HorarioCitacion horario) {
        LocalTime hora = inicio.toLocalTime();
        if (hora.isBefore(horario.apertura()) || hora.isAfter(horario.cierre().minus(horario.duracion()))) {
            throw new FueraDeHorarioException("La cita debe empezar y terminar dentro del horario del servicio ("
                    + horario.apertura() + "-" + horario.cierre() + ").");
        }
    }

    /** Se valida el mismo texto que se guarda: {@code trim()} quita también los caracteres de control (PX-2). */
    private void validarTexto(String valor, String campo) {
        if (valor == null || valor.trim().isBlank()) {
            throw new DatosReprogramacionInvalidosException("El campo " + campo + " es obligatorio.");
        }
    }
}
