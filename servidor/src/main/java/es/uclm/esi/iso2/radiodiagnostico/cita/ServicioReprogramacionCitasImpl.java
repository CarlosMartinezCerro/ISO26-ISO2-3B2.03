package es.uclm.esi.iso2.radiodiagnostico.cita;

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

    public ServicioReprogramacionCitasImpl(CitaRepositorio citas) {
        this(citas, Clock.systemDefaultZone());
    }

    /** El reloj se inyecta para poder probar la regla de "fecha futura". */
    public ServicioReprogramacionCitasImpl(CitaRepositorio citas, Clock reloj) {
        this.citas = Objects.requireNonNull(citas, "El repositorio de citas es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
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
        validarHorario(nuevaFechaHora);
        if (citas.existeSolapamiento(cita.sala(), nuevaFechaHora, Cita.DURACION, cita.id())) {
            throw new HuecoOcupadoException("La sala " + cita.sala() + " ya está ocupada el "
                    + nuevaFechaHora.format(FORMATO_FECHA) + ".");
        }

        Cita reprogramada = cita.reprogramar(nuevaFechaHora, motivo.trim());
        citas.actualizar(reprogramada);
        // TODO(CdU6): notificar al paciente la nueva fecha de la cita.
        return reprogramada;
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
    private void validarHorario(LocalDateTime inicio) {
        LocalTime hora = inicio.toLocalTime();
        if (hora.isBefore(Cita.HORA_APERTURA) || hora.isAfter(Cita.HORA_CIERRE.minus(Cita.DURACION))) {
            throw new FueraDeHorarioException("La cita debe empezar y terminar dentro del horario del servicio ("
                    + Cita.HORA_APERTURA + "-" + Cita.HORA_CIERRE + ").");
        }
    }

    /** Se valida el mismo texto que se guarda: {@code trim()} quita también los caracteres de control (PX-2). */
    private void validarTexto(String valor, String campo) {
        if (valor == null || valor.trim().isBlank()) {
            throw new DatosReprogramacionInvalidosException("El campo " + campo + " es obligatorio.");
        }
    }
}
