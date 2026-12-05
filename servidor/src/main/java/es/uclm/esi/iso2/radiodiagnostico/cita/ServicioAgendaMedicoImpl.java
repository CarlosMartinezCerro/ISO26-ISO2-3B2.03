package es.uclm.esi.iso2.radiodiagnostico.cita;

import es.uclm.esi.iso2.radiodiagnostico.prueba.RegistroMedicos;
import es.uclm.esi.iso2.radiodiagnostico.prueba.UsuarioNoMedicoException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/** Implementación del CdU28 (D-021). */
public class ServicioAgendaMedicoImpl implements ServicioAgendaMedico {

    /** Citas que ocupan la agenda: no se pueden quedar fuera al modificarla ni al cerrarla. */
    private static final Set<EstadoCita> ESTADOS_ACTIVOS = Set.of(EstadoCita.ASIGNADA, EstadoCita.CONFIRMADA);

    private final AgendaMedicoRepositorio agendas;
    private final CitaRepositorio citas;
    private final RegistroMedicos medicos;
    private final Clock reloj;

    public ServicioAgendaMedicoImpl(AgendaMedicoRepositorio agendas, CitaRepositorio citas,
                                    RegistroMedicos medicos) {
        this(agendas, citas, medicos, Clock.systemDefaultZone());
    }

    /** El reloj se inyecta para poder probar la regla de "no se gestionan días pasados". */
    public ServicioAgendaMedicoImpl(AgendaMedicoRepositorio agendas, CitaRepositorio citas,
                                    RegistroMedicos medicos, Clock reloj) {
        this.agendas = Objects.requireNonNull(agendas, "El repositorio de agendas es obligatorio");
        this.citas = Objects.requireNonNull(citas, "El repositorio de citas es obligatorio");
        this.medicos = Objects.requireNonNull(medicos, "El registro de médicos es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    @Override
    public AgendaMedico definirAgenda(String dniMedico, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin,
                                      String sala) {
        String dni = validarMedico(dniMedico);
        validarFechaGestionable(fecha);
        validarFranja(horaInicio, horaFin);
        String salaLimpia = validarSala(sala);

        AgendaMedico nueva = new AgendaMedico(dni, fecha, horaInicio, horaFin, salaLimpia);
        for (AgendaMedico otra : agendas.buscarPorFecha(fecha)) {
            if (!otra.dniMedico().equals(dni) && nueva.seSolapaCon(otra)) {
                throw new AgendaEnConflictoException("La sala " + salaLimpia + " ya está asignada al médico "
                        + otra.dniMedico() + " de " + otra.horaInicio() + " a " + otra.horaFin() + ".");
            }
        }
        Optional<AgendaMedico> anterior = agendas.buscar(dni, fecha);
        if (anterior.isPresent()) {
            List<Cita> fuera = citasActivas(anterior.get()).stream().filter(c -> !nueva.contiene(c)).toList();
            if (!fuera.isEmpty()) {
                throw new AgendaEnConflictoException("No se puede cambiar la agenda: la cita " + fuera.get(0).id()
                        + " de las " + fuera.get(0).fechaHora().toLocalTime() + " quedaría fuera.");
            }
        }
        agendas.guardar(nueva);
        return nueva;
    }

    @Override
    public AgendaDia consultarAgenda(String dniMedico, LocalDate fecha) {
        String dni = validarMedico(dniMedico);
        if (fecha == null) {
            throw new DatosAgendaInvalidosException("El campo fecha es obligatorio.");
        }
        AgendaMedico agenda = buscarAgenda(dni, fecha);
        List<Cita> delDia = citas.buscarEntreFechas(fecha, fecha).stream()
                .filter(cita -> cita.estado() != EstadoCita.CANCELADA && agenda.contiene(cita))
                .sorted(Comparator.comparing(Cita::fechaHora))
                .toList();
        return new AgendaDia(agenda, delDia);
    }

    @Override
    public AgendaMedico cerrarAgenda(String dniMedico, LocalDate fecha) {
        String dni = validarMedico(dniMedico);
        validarFechaGestionable(fecha);
        AgendaMedico agenda = buscarAgenda(dni, fecha);
        List<Cita> activas = citasActivas(agenda);
        if (!activas.isEmpty()) {
            throw new AgendaEnConflictoException("No se puede cerrar la agenda: tiene " + activas.size()
                    + " cita(s) asignada(s) o confirmada(s). Cancélelas o reprográmelas antes.");
        }
        agendas.eliminar(dni, fecha);
        return agenda;
    }

    private AgendaMedico buscarAgenda(String dni, LocalDate fecha) {
        return agendas.buscar(dni, fecha).orElseThrow(() -> new AgendaNoEncontradaException(
                "El médico " + dni + " no tiene agenda el " + fecha + "."));
    }

    private List<Cita> citasActivas(AgendaMedico agenda) {
        return citas.buscarEntreFechas(agenda.fecha(), agenda.fecha()).stream()
                .filter(cita -> ESTADOS_ACTIVOS.contains(cita.estado()) && agenda.contiene(cita))
                .sorted(Comparator.comparing(Cita::fechaHora))
                .toList();
    }

    /** El DNI se compara en mayúsculas y sin espacios, como en el CdU13/CdU14 (RegistroMedicos). */
    private String validarMedico(String dniMedico) {
        if (dniMedico == null || dniMedico.isBlank()) {
            throw new DatosAgendaInvalidosException("El campo dniMedico es obligatorio.");
        }
        String dni = dniMedico.trim().toUpperCase(Locale.ROOT);
        if (!medicos.esMedico(dni)) {
            throw new UsuarioNoMedicoException("El DNI " + dni + " no corresponde a un médico registrado.");
        }
        return dni;
    }

    private void validarFechaGestionable(LocalDate fecha) {
        if (fecha == null) {
            throw new DatosAgendaInvalidosException("El campo fecha es obligatorio.");
        }
        if (fecha.isBefore(LocalDate.now(reloj))) {
            throw new DatosAgendaInvalidosException("No se puede gestionar la agenda de un día pasado.");
        }
    }

    /** Franja dentro del horario del servicio (el mismo del CdU26) y en tramos de la duración de una cita. */
    private void validarFranja(LocalTime inicio, LocalTime fin) {
        if (inicio == null || fin == null) {
            throw new DatosAgendaInvalidosException("Los campos horaInicio y horaFin son obligatorios.");
        }
        if (!inicio.isBefore(fin)) {
            throw new DatosAgendaInvalidosException("La hora de inicio debe ser anterior a la hora de fin.");
        }
        if (inicio.isBefore(Cita.HORA_APERTURA) || fin.isAfter(Cita.HORA_CIERRE)) {
            throw new FueraDeHorarioException("La agenda debe estar dentro del horario del servicio ("
                    + Cita.HORA_APERTURA + "-" + Cita.HORA_CIERRE + ").");
        }
        long tramo = Cita.DURACION.toMinutes();
        if (!enTramo(inicio, tramo) || !enTramo(fin, tramo)) {
            throw new DatosAgendaInvalidosException("Las horas deben ser en punto o y media (tramos de "
                    + tramo + " minutos).");
        }
    }

    private static boolean enTramo(LocalTime hora, long minutos) {
        return hora.getSecond() == 0 && hora.getNano() == 0 && hora.getMinute() % minutos == 0;
    }

    private String validarSala(String sala) {
        if (sala == null || sala.trim().isEmpty()) {
            throw new DatosAgendaInvalidosException("El campo sala es obligatorio.");
        }
        String limpia = sala.trim();
        if (limpia.length() > LONGITUD_MAXIMA_SALA) {
            throw new DatosAgendaInvalidosException("La sala no puede tener más de " + LONGITUD_MAXIMA_SALA
                    + " caracteres.");
        }
        return limpia;
    }
}
