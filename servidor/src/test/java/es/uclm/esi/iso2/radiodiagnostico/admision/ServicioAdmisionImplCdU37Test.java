package es.uclm.esi.iso2.radiodiagnostico.admision;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import es.uclm.esi.iso2.radiodiagnostico.paciente.Paciente;
import es.uclm.esi.iso2.radiodiagnostico.paciente.PacienteNoEncontradoException;
import es.uclm.esi.iso2.radiodiagnostico.paciente.PacienteRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.sistemasexternos.SistemaAdmision;
import es.uclm.esi.iso2.radiodiagnostico.sistemasexternos.SistemaAdmisionSimulado;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas del servicio del CdU37 diseñadas en {@code docs/testing/CdU37-diseno-pruebas.md}
 * (unidades SA, SQ y SC): each use, pairwise, valores límite, decisiones, MC/DC y conjetura de errores.
 *
 * <p>Los casos de SA se escriben con los códigos del apartado 4.1 y sus resultados esperados se leen de
 * {@code /cdu37/sa-eachuse.csv} y {@code /cdu37/sa-pairwise.csv}. Reloj fijo a las 09:30 de HOY.
 * Todos los DNI son ficticios.
 */
@DisplayName("CdU37 · Servicio de admisión (diseño de pruebas)")
class ServicioAdmisionImplCdU37Test {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    static final LocalDate HOY = LocalDate.of(2027, 3, 15);
    static final LocalTime AHORA = LocalTime.of(9, 30);
    static final String PACIENTE = "12345678Z";
    static final String OTRO_PACIENTE = "11111111H";
    static final String CITA = "CITA-1";
    static final String CITA_OTRO = "CITA-OTRO";

    /** Sistema de admisión que responde lo que se le indique (variable S del apartado 4.1). */
    static final class SistemaFalso implements SistemaAdmision {
        String episodio = "EP-1";
        RuntimeException fallo;
        int llamadas;

        @Override
        public String registrar(Admision admision) {
            llamadas++;
            if (fallo != null) {
                throw fallo;
            }
            return episodio;
        }
    }

    /** Contexto de cada caso: repositorios en memoria con dos pacientes y reloj fijo. */
    static final class Contexto {
        final CitaRepositorioEnMemoria citas = new CitaRepositorioEnMemoria();
        final PacienteRepositorioEnMemoria pacientes = new PacienteRepositorioEnMemoria();
        final AdmisionRepositorioEnMemoria admisiones = new AdmisionRepositorioEnMemoria();
        final SistemaFalso sistema = new SistemaFalso();
        final ServicioAdmisionImpl servicio;

        Contexto() {
            this(LocalDateTime.of(HOY, AHORA));
        }

        Contexto(LocalDateTime ahora) {
            servicio = new ServicioAdmisionImpl(citas, pacientes, admisiones, sistema,
                    Clock.fixed(ahora.atZone(ZONA).toInstant(), ZONA));
            pacientes.guardar(new Paciente(PACIENTE, "Paciente", "Ficticio", LocalDate.of(1990, 1, 1), "600000000"));
            pacientes.guardar(new Paciente(OTRO_PACIENTE, "Otro", "Ficticio", LocalDate.of(1985, 5, 5), "600000001"));
            cita(CITA_OTRO, OTRO_PACIENTE, LocalDateTime.of(HOY, LocalTime.of(11, 0)), EstadoCita.ASIGNADA);
        }

        void cita(String id, String dni, LocalDateTime cuando, EstadoCita estado) {
            citas.guardar(new Cita(id, "SOL-" + id, dni, "Radiografía", cuando, "SALA-1", estado));
        }

        void admisionPrevia(String id) {
            admisiones.guardarSiNoExiste(new Admision(id, PACIENTE, "Radiografía", "SALA-1",
                    LocalDateTime.of(HOY, LocalTime.of(10, 0)), LocalDateTime.of(HOY, LocalTime.of(9, 0)), "EP-0"));
        }

        int guardadas() {
            return admisiones.buscarPorFecha(HOY).size() + admisiones.buscarPorFecha(HOY.minusDays(1)).size()
                    + admisiones.buscarPorFecha(HOY.plusDays(1)).size();
        }
    }

    // ---------------------------------------------------------------- SA · registrarAdmision

    /** Un caso de SA escrito con los códigos del apartado 4.1. */
    static void comprobarSa(String id, String c, String d, String e, String f, String a, String s, String resultado) {
        Contexto ctx = new Contexto();
        ctx.cita(CITA, PACIENTE, LocalDateTime.of(dia(f), LocalTime.of(10, 0)), estado(e));
        if ("A2".equals(a)) {
            ctx.admisionPrevia(CITA);
        }
        sistema(ctx.sistema, s);
        int antes = ctx.guardadas();

        esperar(id, resultado, () -> {
            Admision admision = ctx.servicio.registrarAdmision(cita(c), dni(d));
            assertEquals(CITA, admision.idCita(), id);
            assertEquals(PACIENTE, admision.dniPaciente(), id);
            assertEquals("EP-1", admision.numeroEpisodio(), id);
            assertEquals(LocalDateTime.of(HOY, AHORA), admision.fechaHoraLlegada(), id);
        });
        int esperadas = "OK".equals(resultado) ? antes + 1 : antes;
        assertEquals(esperadas, ctx.guardadas(), id + ": admisiones guardadas");
        // La admisión no cambia la cita: el CdU20 la sigue viendo igual.
        assertEquals(estado(e), ctx.citas.buscarPorId(CITA).orElseThrow().estado(), id + ": estado de la cita");
    }

    static void esperar(String id, String resultado, Runnable llamada) {
        switch (resultado) {
            case "OK" -> llamada.run();
            case "DATOS" -> assertThrows(DatosAdmisionInvalidosException.class, llamada::run, id);
            case "PACIENTE_NO_ENCONTRADO" -> assertThrows(PacienteNoEncontradoException.class, llamada::run, id);
            case "CITA_NO_ENCONTRADA" -> assertThrows(CitaNoEncontradaException.class, llamada::run, id);
            case "NO_ADMISIBLE" -> assertThrows(CitaNoAdmisibleException.class, llamada::run, id);
            case "YA_REGISTRADA" -> assertThrows(AdmisionYaRegistradaException.class, llamada::run, id);
            case "NO_DISPONIBLE" -> assertThrows(SistemaAdmisionNoDisponibleException.class, llamada::run, id);
            default -> fail(id + ": resultado esperado desconocido " + resultado);
        }
    }

    static String cita(String c) {
        return switch (c) {
            case "C1" -> CITA;
            case "C2" -> "  " + CITA + " ";
            case "C3" -> null;
            case "C4" -> "";
            case "C5" -> "   ";
            case "C6" -> "CITA-9";
            case "C7" -> CITA_OTRO;
            default -> throw new IllegalArgumentException(c);
        };
    }

    static String dni(String d) {
        return switch (d) {
            case "D1" -> PACIENTE;
            case "D2" -> " 12345678z ";
            case "D3" -> null;
            case "D4" -> "";
            case "D5" -> "  ";
            case "D6" -> "87654321X";
            default -> throw new IllegalArgumentException(d);
        };
    }

    static EstadoCita estado(String e) {
        return switch (e) {
            case "E1" -> EstadoCita.ASIGNADA;
            case "E2" -> EstadoCita.CONFIRMADA;
            case "E3" -> EstadoCita.REALIZADA;
            case "E4" -> EstadoCita.CANCELADA;
            default -> throw new IllegalArgumentException(e);
        };
    }

    static LocalDate dia(String f) {
        return switch (f) {
            case "F1" -> HOY;
            case "F2" -> HOY.minusDays(1);
            case "F3" -> HOY.plusDays(1);
            default -> throw new IllegalArgumentException(f);
        };
    }

    static void sistema(SistemaFalso sistema, String s) {
        switch (s) {
            case "S1" -> { }
            case "S2" -> sistema.fallo = new SistemaAdmisionNoDisponibleException("Sin conexión");
            case "S3" -> sistema.episodio = "  ";
            case "S4" -> sistema.fallo = new IllegalStateException("Error inesperado del sistema externo");
            default -> throw new IllegalArgumentException(s);
        }
    }

    @Nested
    @DisplayName("SA · Each use (apartado 5.1)")
    class EachUse {

        @ParameterizedTest(name = "{0} · {1} {2} {3} {4} {5} {6} → {7}")
        @CsvFileSource(resources = "/cdu37/sa-eachuse.csv", numLinesToSkip = 1)
        @DisplayName("SA-EU · cada valor de cada variable al menos una vez")
        void eachUse(String id, String c, String d, String e, String f, String a, String s, String resultado) {
            comprobarSa(id, c, d, e, f, a, s, resultado);
        }
    }

    @Nested
    @DisplayName("SA · Pairwise (apartado 5.2)")
    class Pairwise {

        @ParameterizedTest(name = "{0} · {1} {2} {3} {4} {5} {6} → {7}")
        @CsvFileSource(resources = "/cdu37/sa-pairwise.csv", numLinesToSkip = 1)
        @DisplayName("SA-PW · todos los pares de valores válidos e inválidos (modelo CdU37-SA.pict.txt)")
        void pairwise(String id, String c, String d, String e, String f, String a, String s, String resultado) {
            comprobarSa(id, c, d, e, f, a, s, resultado);
        }
    }

    @Nested
    @DisplayName("SA · Valores límite del día de la cita (apartado 5.3)")
    class ValoresLimite {

        @ParameterizedTest(name = "{0} · ahora {1}, cita {2} → {3}")
        @CsvSource({
                "SA-VL-01, 2027-03-15T00:00, 2027-03-15T00:00, OK",
                "SA-VL-02, 2027-03-15T23:59, 2027-03-15T00:00, OK",
                "SA-VL-03, 2027-03-15T00:00, 2027-03-15T23:59, OK",
                "SA-VL-04, 2027-03-15T23:59, 2027-03-15T23:59, OK",
                "SA-VL-05, 2027-03-15T00:00, 2027-03-14T23:59, NO_ADMISIBLE",
                "SA-VL-06, 2027-03-15T23:59, 2027-03-16T00:00, NO_ADMISIBLE",
                "SA-VL-07, 2027-03-15T09:30, 2027-03-15T09:00, OK",
                "SA-VL-08, 2027-03-15T09:30, 2027-03-15T20:00, OK",
        })
        @DisplayName("SA-VL · se admite cualquier hora de hoy, antes o después de la cita, y nada de ayer ni de mañana")
        void diaDeLaCita(String id, String ahora, String citaA, String resultado) {
            Contexto ctx = new Contexto(LocalDateTime.parse(ahora));
            ctx.cita(CITA, PACIENTE, LocalDateTime.parse(citaA), EstadoCita.ASIGNADA);
            esperar(id, resultado, () -> ctx.servicio.registrarAdmision(CITA, PACIENTE));
        }
    }

    @Nested
    @DisplayName("SA · Decisiones y MC/DC (apartado 5.4)")
    class Decisiones {

        @ParameterizedTest(name = "{0} · {1} → {2}")
        @CsvSource({
                "SA-MC-01, ASIGNADA,   OK",
                "SA-MC-02, CONFIRMADA, OK",
                "SA-MC-03, REALIZADA,  NO_ADMISIBLE",
                "SA-MC-04, CANCELADA,  NO_ADMISIBLE",
        })
        @DisplayName("SA-MC · estadoValido = ASIGNADA || CONFIRMADA: cada condición decide sola")
        void estadoValido(String id, EstadoCita estado, String resultado) {
            Contexto ctx = new Contexto();
            ctx.cita(CITA, PACIENTE, LocalDateTime.of(HOY, LocalTime.of(10, 0)), estado);
            esperar(id, resultado, () -> ctx.servicio.registrarAdmision(CITA, PACIENTE));
        }

        @ParameterizedTest(name = "{0} · episodio «{1}» → {2}")
        @CsvSource(value = {
                "SA-DC-01, NULL,      NO_DISPONIBLE",
                "SA-DC-02, '',        NO_DISPONIBLE",
                "SA-DC-03, '   ',     NO_DISPONIBLE",
                "SA-DC-04, ' EP-7 ',  OK",
        }, nullValues = "NULL")
        @DisplayName("SA-DC · el número de episodio vacío o nulo no se acepta; con espacios se recorta")
        void episodio(String id, String episodio, String resultado) {
            Contexto ctx = new Contexto();
            ctx.cita(CITA, PACIENTE, LocalDateTime.of(HOY, LocalTime.of(10, 0)), EstadoCita.ASIGNADA);
            ctx.sistema.episodio = episodio;
            esperar(id, resultado, () -> assertEquals("EP-7",
                    ctx.servicio.registrarAdmision(CITA, PACIENTE).numeroEpisodio(), id));
        }

        @Test
        @DisplayName("SA-DC-05 · si otro administrativo la guarda antes (guardarSiNoExiste da false) → ya registrada")
        void carrera() {
            Contexto base = new Contexto();
            AdmisionRepositorio ocupado = new AdmisionRepositorio() {
                @Override
                public boolean guardarSiNoExiste(Admision admision) {
                    return false;
                }

                @Override
                public Optional<Admision> buscarPorCita(String idCita) {
                    return Optional.empty();
                }

                @Override
                public List<Admision> buscarPorFecha(LocalDate fecha) {
                    return List.of();
                }
            };
            base.cita(CITA, PACIENTE, LocalDateTime.of(HOY, LocalTime.of(10, 0)), EstadoCita.ASIGNADA);
            ServicioAdmisionImpl servicio = new ServicioAdmisionImpl(base.citas, base.pacientes, ocupado,
                    new SistemaAdmisionSimulado(),
                    Clock.fixed(LocalDateTime.of(HOY, AHORA).atZone(ZONA).toInstant(), ZONA));
            assertThrows(AdmisionYaRegistradaException.class, () -> servicio.registrarAdmision(CITA, PACIENTE));
        }

        @Test
        @DisplayName("SA-DC-06 · con datos, paciente o cita incorrectos no se llama al sistema de admisión")
        void sinLlamarAlSistema() {
            Contexto ctx = new Contexto();
            ctx.cita(CITA, PACIENTE, LocalDateTime.of(HOY.plusDays(1), LocalTime.of(10, 0)), EstadoCita.ASIGNADA);
            assertThrows(DatosAdmisionInvalidosException.class, () -> ctx.servicio.registrarAdmision(null, PACIENTE));
            assertThrows(PacienteNoEncontradoException.class, () -> ctx.servicio.registrarAdmision(CITA, "87654321X"));
            assertThrows(CitaNoAdmisibleException.class, () -> ctx.servicio.registrarAdmision(CITA, PACIENTE));
            assertEquals(0, ctx.sistema.llamadas);
        }
    }

    @Nested
    @DisplayName("SA · Conjetura de errores (apartado 5.5)")
    class ConjeturaErrores {

        @Test
        @DisplayName("SA-CE-01 · el código de cita distingue mayúsculas, como en el resto de casos de uso → no encontrada")
        void citaEnMinusculas() {
            Contexto ctx = new Contexto();
            ctx.cita(CITA, PACIENTE, LocalDateTime.of(HOY, LocalTime.of(10, 0)), EstadoCita.ASIGNADA);
            assertThrows(CitaNoEncontradaException.class, () -> ctx.servicio.registrarAdmision("cita-1", PACIENTE));
        }

        @Test
        @DisplayName("SA-CE-02 · la cita guardada con el DNI en minúsculas o con espacios sigue siendo del paciente")
        void dniDeLaCitaSinNormalizar() {
            Contexto ctx = new Contexto();
            ctx.cita(CITA, " 12345678z ", LocalDateTime.of(HOY, LocalTime.of(10, 0)), EstadoCita.ASIGNADA);
            assertEquals(PACIENTE, ctx.servicio.registrarAdmision(CITA, PACIENTE).dniPaciente());
        }

        @Test
        @DisplayName("SA-CE-03 · una cita sin DNI no es de nadie → no encontrada (sin NullPointerException)")
        void citaSinDni() {
            Contexto ctx = new Contexto();
            ctx.cita(CITA, null, LocalDateTime.of(HOY, LocalTime.of(10, 0)), EstadoCita.ASIGNADA);
            assertThrows(CitaNoEncontradaException.class, () -> ctx.servicio.registrarAdmision(CITA, PACIENTE));
        }

        @Test
        @DisplayName("SA-CE-04 · admitir dos veces la misma cita: la segunda da ya registrada y no vuelve a llamar al sistema")
        void dosVeces() {
            Contexto ctx = new Contexto();
            ctx.cita(CITA, PACIENTE, LocalDateTime.of(HOY, LocalTime.of(10, 0)), EstadoCita.ASIGNADA);
            ctx.servicio.registrarAdmision(CITA, PACIENTE);
            assertThrows(AdmisionYaRegistradaException.class, () -> ctx.servicio.registrarAdmision(CITA, PACIENTE));
            assertEquals(1, ctx.sistema.llamadas);
        }

        @Test
        @DisplayName("SA-CE-05 · si falla el repositorio al guardar, el error sale del servicio (el controlador da 500)")
        void falloAlGuardar() {
            Contexto base = new Contexto();
            base.cita(CITA, PACIENTE, LocalDateTime.of(HOY, LocalTime.of(10, 0)), EstadoCita.ASIGNADA);
            AdmisionRepositorio roto = new AdmisionRepositorioEnMemoria() {
                @Override
                public boolean guardarSiNoExiste(Admision admision) {
                    throw new IllegalStateException("Base de datos caída");
                }
            };
            ServicioAdmisionImpl servicio = new ServicioAdmisionImpl(base.citas, base.pacientes, roto,
                    base.sistema, Clock.fixed(LocalDateTime.of(HOY, AHORA).atZone(ZONA).toInstant(), ZONA));
            assertThrows(IllegalStateException.class, () -> servicio.registrarAdmision(CITA, PACIENTE));
        }

        @Test
        @DisplayName("SA-CE-06 · el sistema de admisión recibe la cita, el paciente normalizado y la hora de llegada")
        void datosEnviados() {
            Contexto base = new Contexto();
            base.cita(CITA, PACIENTE, LocalDateTime.of(HOY, LocalTime.of(10, 0)), EstadoCita.CONFIRMADA);
            Admision[] enviada = new Admision[1];
            ServicioAdmisionImpl servicio = new ServicioAdmisionImpl(base.citas, base.pacientes, base.admisiones,
                    admision -> {
                        enviada[0] = admision;
                        return "EP-9";
                    }, Clock.fixed(LocalDateTime.of(HOY, AHORA).atZone(ZONA).toInstant(), ZONA));
            servicio.registrarAdmision(" " + CITA + " ", " 12345678z ");
            assertEquals(new Admision(CITA, PACIENTE, "Radiografía", "SALA-1", LocalDateTime.of(HOY, LocalTime.of(10, 0)),
                    LocalDateTime.of(HOY, AHORA), null), enviada[0]);
        }
    }

    // ---------------------------------------------------------------- SQ · consultarAdmisiones

    @Nested
    @DisplayName("SQ · consultarAdmisiones (apartado 5.6)")
    class Consultar {

        @Test
        @DisplayName("SQ-EU-01 · fecha nula → datos inválidos")
        void sinFecha() {
            assertThrows(DatosAdmisionInvalidosException.class, () -> new Contexto().servicio.consultarAdmisiones(null));
        }

        @Test
        @DisplayName("SQ-VL-01 · día sin admisiones → lista vacía")
        void vacio() {
            assertTrue(new Contexto().servicio.consultarAdmisiones(HOY).isEmpty());
        }

        @Test
        @DisplayName("SQ-EU-02 · solo las del día, ordenadas por la hora de la cita y, a la misma hora, por código")
        void ordenYFiltro() {
            Contexto ctx = new Contexto();
            guardar(ctx, "CITA-B", HOY, "11:00");
            guardar(ctx, "CITA-C", HOY, "09:00");
            guardar(ctx, "CITA-A", HOY, "11:00");
            guardar(ctx, "CITA-D", HOY.plusDays(1), "08:00");
            List<String> ids = ctx.servicio.consultarAdmisiones(HOY).stream().map(Admision::idCita).toList();
            assertEquals(List.of("CITA-C", "CITA-A", "CITA-B"), ids);
        }

        private void guardar(Contexto ctx, String id, LocalDate dia, String hora) {
            assertTrue(ctx.admisiones.guardarSiNoExiste(new Admision(id, PACIENTE, "Radiografía", "SALA-1",
                    LocalDateTime.of(dia, LocalTime.parse(hora)), LocalDateTime.of(HOY, AHORA), "EP-" + id)));
        }
    }

    // ---------------------------------------------------------------- SC · constructores

    @Nested
    @DisplayName("SC · Constructores")
    class Constructores {

        @ParameterizedTest(name = "{0} · falta {1}")
        @CsvSource({ "SC-01, citas", "SC-02, pacientes", "SC-03, admisiones", "SC-04, sistema", "SC-05, reloj" })
        @DisplayName("SC · cada dependencia es obligatoria")
        void obligatorias(String id, String falta) {
            Contexto ctx = new Contexto();
            assertThrows(NullPointerException.class, () -> new ServicioAdmisionImpl(
                    "citas".equals(falta) ? null : ctx.citas,
                    "pacientes".equals(falta) ? null : ctx.pacientes,
                    "admisiones".equals(falta) ? null : ctx.admisiones,
                    "sistema".equals(falta) ? null : ctx.sistema,
                    "reloj".equals(falta) ? null : Clock.systemDefaultZone()), id);
        }

        @Test
        @DisplayName("SC-06 · el constructor sin reloj usa el del sistema")
        void relojPorDefecto() {
            Contexto ctx = new Contexto();
            ServicioAdmisionImpl servicio = new ServicioAdmisionImpl(ctx.citas, ctx.pacientes, ctx.admisiones,
                    ctx.sistema);
            LocalDate hoy = LocalDate.now();
            ctx.cita("CITA-HOY", PACIENTE, hoy.atTime(LocalTime.NOON), EstadoCita.ASIGNADA);
            assertFalse(servicio.registrarAdmision("CITA-HOY", PACIENTE).numeroEpisodio().isBlank());
        }
    }
}
