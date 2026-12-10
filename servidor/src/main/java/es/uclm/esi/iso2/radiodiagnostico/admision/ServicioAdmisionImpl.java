package es.uclm.esi.iso2.radiodiagnostico.admision;

import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import es.uclm.esi.iso2.radiodiagnostico.paciente.PacienteNoEncontradoException;
import es.uclm.esi.iso2.radiodiagnostico.paciente.PacienteRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.sistemasexternos.SistemaAdmision;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Implementación del CdU37 (D-030). Reutiliza los pacientes del CdU22, las citas del CdU25 y la misma
 * regla de privacidad que el CdU2, el CdU4 y el CdU8: una cita de otro paciente se trata como si no existiera.
 */
public class ServicioAdmisionImpl implements ServicioAdmision {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final CitaRepositorio citas;
    private final PacienteRepositorio pacientes;
    private final AdmisionRepositorio admisiones;
    private final SistemaAdmision sistemaAdmision;
    private final Clock reloj;

    public ServicioAdmisionImpl(CitaRepositorio citas, PacienteRepositorio pacientes,
                                AdmisionRepositorio admisiones, SistemaAdmision sistemaAdmision) {
        this(citas, pacientes, admisiones, sistemaAdmision, Clock.systemDefaultZone());
    }

    /** El reloj se inyecta para poder fijar «hoy» en las pruebas. */
    public ServicioAdmisionImpl(CitaRepositorio citas, PacienteRepositorio pacientes,
                                AdmisionRepositorio admisiones, SistemaAdmision sistemaAdmision, Clock reloj) {
        this.citas = Objects.requireNonNull(citas, "El repositorio de citas es obligatorio");
        this.pacientes = Objects.requireNonNull(pacientes, "El repositorio de pacientes es obligatorio");
        this.admisiones = Objects.requireNonNull(admisiones, "El repositorio de admisiones es obligatorio");
        this.sistemaAdmision = Objects.requireNonNull(sistemaAdmision, "El sistema de admisión es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    @Override
    public Admision registrarAdmision(String idCita, String dniPaciente) {
        // Primero los datos y después el paciente y la cita, como en el CdU8: así no se revela
        // si un DNI o una cita existen a quien manda datos incompletos.
        String codigo = obligatorio(idCita, "idCita");
        String dni = obligatorio(dniPaciente, "dniPaciente").toUpperCase(Locale.ROOT);

        if (pacientes.buscarPorDni(dni).isEmpty()) {
            throw new PacienteNoEncontradoException("No existe ningún paciente con el DNI " + dni + ".");
        }
        Cita cita = citas.buscarPorId(codigo)
                .filter(c -> dni.equalsIgnoreCase(c.dniPaciente() == null ? null : c.dniPaciente().trim()))
                .orElseThrow(() -> new CitaNoEncontradaException(
                        "No existe la cita " + codigo + " para este paciente."));

        LocalDateTime ahora = LocalDateTime.now(reloj);
        comprobarAdmisible(cita, ahora.toLocalDate());
        if (admisiones.buscarPorCita(cita.id()).isPresent()) {
            throw yaRegistrada(cita);
        }

        Admision sinEpisodio = new Admision(cita.id(), dni, cita.tipoPrueba(), cita.sala(),
                cita.fechaHora(), ahora, null);
        String episodio = episodio(sinEpisodio);
        Admision admision = new Admision(cita.id(), dni, cita.tipoPrueba(), cita.sala(),
                cita.fechaHora(), ahora, episodio);
        if (!admisiones.guardarSiNoExiste(admision)) {
            // Otro administrativo la ha admitido entre la comprobación y el guardado (PX-2).
            throw yaRegistrada(cita);
        }
        return admision;
    }

    @Override
    public List<Admision> consultarAdmisiones(LocalDate fecha) {
        if (fecha == null) {
            throw new DatosAdmisionInvalidosException("El campo fecha es obligatorio.");
        }
        return admisiones.buscarPorFecha(fecha).stream()
                .sorted(Comparator.comparing(Admision::fechaHoraCita).thenComparing(Admision::idCita))
                .toList();
    }

    /**
     * Solo se admiten citas de hoy que sigan ASIGNADA o CONFIRMADA: una CANCELADA (CdU27/CdU4) o ya
     * REALIZADA (CdU20) no espera a nadie.
     */
    private static void comprobarAdmisible(Cita cita, LocalDate hoy) {
        boolean estadoValido = cita.estado() == EstadoCita.ASIGNADA || cita.estado() == EstadoCita.CONFIRMADA;
        if (!estadoValido) {
            throw new CitaNoAdmisibleException("La cita " + cita.id() + " está " + cita.estado()
                    + ": solo se admiten citas ASIGNADA o CONFIRMADA.");
        }
        if (!cita.fechaHora().toLocalDate().equals(hoy)) {
            throw new CitaNoAdmisibleException("La cita " + cita.id() + " es del "
                    + cita.fechaHora().format(FECHA) + ": solo se admiten las citas de hoy.");
        }
    }

    /** Pide el número de episodio al sistema de admisión; si no responde o no da número, no se guarda nada. */
    private String episodio(Admision admision) {
        String episodio;
        try {
            episodio = sistemaAdmision.registrar(admision);
        } catch (SistemaAdmisionNoDisponibleException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new SistemaAdmisionNoDisponibleException(NO_DISPONIBLE, e);
        }
        if (episodio == null || episodio.isBlank()) {
            throw new SistemaAdmisionNoDisponibleException(NO_DISPONIBLE);
        }
        return episodio.trim();
    }

    static final String NO_DISPONIBLE =
            "El sistema de admisión del hospital no está disponible. Inténtelo de nuevo más tarde.";

    private static AdmisionYaRegistradaException yaRegistrada(Cita cita) {
        return new AdmisionYaRegistradaException("La admisión de la cita " + cita.id() + " ya está registrada.");
    }

    private static String obligatorio(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new DatosAdmisionInvalidosException("El campo " + campo + " es obligatorio.");
        }
        return valor.trim();
    }
}
