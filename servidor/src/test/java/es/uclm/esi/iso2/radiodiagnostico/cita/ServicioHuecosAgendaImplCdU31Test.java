package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

import es.uclm.esi.iso2.radiodiagnostico.prueba.RegistroMedicosSimulado;
import es.uclm.esi.iso2.radiodiagnostico.prueba.UsuarioNoMedicoException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas del servicio del CdU31 diseñadas en {@code docs/testing/CdU31-diseno-pruebas.md}
 * (unidades SB, SQ, SU y SC): each use, pairwise, valores límite, decisiones y MC/DC.
 *
 * <p>Los casos de SB se escriben con los códigos del apartado 4.1 y sus resultados esperados se leen de
 * {@code /cdu31/sb-eachuse.csv} y {@code /cdu31/sb-pairwise.csv}. Agenda de prueba: 09:00-11:00 en SALA-1,
 * con cuatro huecos (09:00, 09:30, 10:00 y 10:30). Todos los DNI son ficticios.
 */
@DisplayName("CdU31 · Servicio de huecos de agenda (diseño de pruebas)")
class ServicioHuecosAgendaImplCdU31Test {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    static final LocalDate HOY = LocalDate.of(2027, 3, 15);
    static final LocalDate MANANA = HOY.plusDays(1);
    static final LocalDate AYER = HOY.minusDays(1);
    static final String MEDICO = "00000001R";
    static final String SALA = "SALA-1";
    static final Set<LocalTime> HUECOS = Set.of(LocalTime.of(9, 0), LocalTime.of(9, 30), LocalTime.of(10, 0),
            LocalTime.of(10, 30));

    /** Contexto de cada caso: repositorios en memoria y reloj fijo a las 10:00 de HOY. */
    static final class Contexto {
        final AgendaMedicoRepositorioEnMemoria agendas = new AgendaMedicoRepositorioEnMemoria();
        final CitaRepositorioEnMemoria citas = new CitaRepositorioEnMemoria();
        final BloqueoHuecoRepositorioEnMemoria bloqueos = new BloqueoHuecoRepositorioEnMemoria();
        final ServicioHuecosAgendaImpl servicio = new ServicioHuecosAgendaImpl(agendas, citas, bloqueos,
                new RegistroMedicosSimulado(), Clock.fixed(HOY.atTime(10, 0).atZone(ZONA).toInstant(), ZONA));

        void agenda(LocalDate dia) {
            agendas.guardar(new AgendaMedico(MEDICO, dia, LocalTime.of(9, 0), LocalTime.of(11, 0), SALA));
        }

        void cita(String id, LocalDate dia, String hora, EstadoCita estado) {
            citas.guardar(new Cita(id, "SOL-" + id, "FICTICIO-001", "Radiografía",
                    LocalDateTime.of(dia, LocalTime.parse(hora)), SALA, estado));
        }

        void bloqueo(LocalDate dia, String hora) {
            bloqueos.guardar(new BloqueoHueco(MEDICO, dia, LocalTime.parse(hora), SALA, "Bloqueo previo"));
        }

        /** "09:00 LIBRE, 09:30 OCUPADO..." de la agenda de ese día. */
        String estados(LocalDate dia) {
            return servicio.consultarHuecos(MEDICO, dia).huecos().stream()
                    .map(h -> h.horaInicio() + " " + h.estado()).collect(Collectors.joining(", "));
        }
    }

    // ---------------------------------------------------------------- SB · bloquearHueco

    /** Un caso de SB escrito con los códigos del apartado 4.1. */
    static void comprobarSb(String id, String d, String f, String h, String m, String e, String resultado) {
        Contexto ctx = new Contexto();
        LocalDate fecha = fecha(f);
        LocalDate dia = fecha == null ? MANANA : fecha;
        LocalTime hora = hora(h);
        preparar(ctx, e, dia, hora);
        int antes = ctx.bloqueos.buscarPorAgenda(MEDICO, dia).size();

        esperar(id, resultado, () -> ctx.servicio.bloquearHueco(dni(d), fecha, hora, motivo(m)));
        int esperados = "OK".equals(resultado) ? antes + 1 : antes;
        assertEquals(esperados, ctx.bloqueos.buscarPorAgenda(MEDICO, dia).size(), id + ": bloqueos guardados");
    }

    /** Estado del hueco probado (apartado 4.1, variable E). */
    static void preparar(Contexto ctx, String e, LocalDate dia, LocalTime hora) {
        String enHueco = hora != null && HUECOS.contains(hora) ? hora.toString() : "09:00";
        if (!"E5".equals(e)) {
            ctx.agenda(dia);
        }
        switch (e) {
            case "E1", "E5" -> { }
            case "E2" -> ctx.cita("C-E2", dia, enHueco, EstadoCita.ASIGNADA);
            case "E3" -> ctx.bloqueo(dia, enHueco);
            case "E4" -> ctx.cita("C-E4", dia, enHueco, EstadoCita.CANCELADA);
            case "E6" -> ctx.cita("C-E6", dia, "09:45", EstadoCita.ASIGNADA);
            default -> throw new IllegalArgumentException(e);
        }
    }

    static void esperar(String id, String resultado, Runnable llamada) {
        switch (resultado) {
            case "OK" -> llamada.run();
            case "DATOS" -> assertThrows(DatosHuecoInvalidosException.class, llamada::run, id);
            case "NO_MEDICO" -> assertThrows(UsuarioNoMedicoException.class, llamada::run, id);
            case "NO_ENCONTRADA" -> assertThrows(AgendaNoEncontradaException.class, llamada::run, id);
            case "OCUPADO" -> assertThrows(HuecoOcupadoException.class, llamada::run, id);
            case "YA_BLOQUEADO" -> assertThrows(HuecoYaBloqueadoException.class, llamada::run, id);
            case "NO_BLOQUEADO" -> assertThrows(HuecoNoBloqueadoException.class, llamada::run, id);
            default -> fail(id + ": resultado esperado desconocido " + resultado);
        }
    }

    static String dni(String d) {
        return switch (d) {
            case "D1" -> MEDICO;
            case "D2" -> " 00000001r ";
            case "D3" -> null;
            case "D4" -> "";
            case "D5" -> " ";
            case "D6" -> "12345678Z";
            default -> throw new IllegalArgumentException(d);
        };
    }

    static LocalDate fecha(String f) {
        return switch (f) {
            case "F1" -> HOY;
            case "F2" -> MANANA;
            case "F3" -> AYER;
            case "F4" -> null;
            default -> throw new IllegalArgumentException(f);
        };
    }

    static LocalTime hora(String h) {
        return switch (h) {
            case "H1" -> LocalTime.of(9, 0);
            case "H2" -> LocalTime.of(10, 30);
            case "H3" -> LocalTime.of(11, 0);
            case "H4" -> LocalTime.of(8, 30);
            case "H5" -> LocalTime.of(9, 15);
            case "H6" -> null;
            case "H7" -> LocalTime.of(10, 0);
            default -> LocalTime.parse(h);
        };
    }

    static String motivo(String m) {
        return switch (m) {
            case "M1" -> "Mantenimiento de la sala";
            case "M2" -> "x";
            case "M3" -> "x".repeat(200);
            case "M4" -> "x".repeat(201);
            case "M5" -> null;
            case "M6" -> "";
            case "M7" -> " ";
            case "M8" -> " " + "x".repeat(200) + " ";
            default -> throw new IllegalArgumentException(m);
        };
    }

    @Nested
    @DisplayName("SB · Each use")
    class EachUseBloquear {

        @ParameterizedTest(name = "{0} · {1} {2} {3} {4} {5} → {6}")
        @CsvFileSource(resources = "/cdu31/sb-eachuse.csv", numLinesToSkip = 1, encoding = "UTF-8")
        @DisplayName("SB · each use (apartado 6.1)")
        void eachUse(String id, String d, String f, String h, String m, String e, String resultado) {
            comprobarSb(id, d, f, h, m, e, resultado);
        }
    }

    @Nested
    @DisplayName("SB · Pairwise")
    class PairwiseBloquear {

        @ParameterizedTest(name = "{0} · {1} {2} {3} {4} {5} → {6}")
        @CsvFileSource(resources = "/cdu31/sb-pairwise.csv", numLinesToSkip = 1, encoding = "UTF-8")
        @DisplayName("SB · pairwise de los valores válidos (apartado 7.1, generado con PICT)")
        void pairwise(String id, String d, String f, String h, String m, String e, String resultado) {
            comprobarSb(id, d, f, h, m, e, resultado);
        }
    }

    @Nested
    @DisplayName("SB · Valores límite")
    class ValoresLimiteBloquear {

        @ParameterizedTest(name = "{0} · hora {1} → {2}")
        @CsvSource({
                "SB-VL-01, 08:30, DATOS",   // justo antes de la agenda
                "SB-VL-02, 09:00, OK",      // primer hueco
                "SB-VL-03, 09:15, DATOS",   // dentro, pero no empieza ningún hueco
                "SB-VL-04, 10:30, OK",      // último hueco
                "SB-VL-05, 10:59, DATOS",   // un minuto antes del fin: no es inicio de hueco
                "SB-VL-06, 11:00, DATOS",   // fin de la agenda: ya no hay hueco
        })
        @DisplayName("SB · hora: bordes de la agenda 09:00-11:00 (apartado 4.1)")
        void hora(String id, String hora, String resultado) {
            comprobarSb(id, "D1", "F2", hora, "M1", "E1", resultado);
        }

        @ParameterizedTest(name = "{0} · motivo {1} → {2}")
        @CsvSource({
                "SB-VL-07, M2, OK",      // 1 carácter
                "SB-VL-08, M3, OK",      // 200 caracteres
                "SB-VL-09, M4, DATOS",   // 201 caracteres
                "SB-VL-10, M8, OK",      // 202 con espacios, 200 sin ellos
                "SB-VL-11, M6, DATOS",   // vacío
        })
        @DisplayName("SB · motivo: longitudes 0, 1, 200, 201 (apartado 4.1)")
        void motivo(String id, String m, String resultado) {
            comprobarSb(id, "D1", "F2", "H1", m, "E1", resultado);
        }

        @Test
        @DisplayName("SB-VL-12 · el motivo se guarda sin los espacios de los extremos")
        void motivoRecortado() {
            Contexto ctx = new Contexto();
            ctx.agenda(MANANA);

            Hueco hueco = ctx.servicio.bloquearHueco(MEDICO, MANANA, LocalTime.of(9, 0), "  Avería del equipo  ");

            assertEquals("Avería del equipo", hueco.motivo());
            assertEquals("Avería del equipo",
                    ctx.bloqueos.buscar(MEDICO, MANANA, LocalTime.of(9, 0)).orElseThrow().motivo());
        }

        @Test
        @DisplayName("SB-VL-13 · se puede bloquear un hueco de hoy (la fecha límite es HOY, no mañana)")
        void hoy() {
            comprobarSb("SB-VL-13", "D1", "F1", "H2", "M1", "E1", "OK");
        }
    }

    @Nested
    @DisplayName("SB · Cobertura de decisiones")
    class DecisionesBloquear {

        @ParameterizedTest(name = "{0} · {1} {2} {3} {4} {5} → {6}")
        @CsvSource({
                "SB-DC-01, D3, F2, H1, M1, E1, DATOS",          // d1 = V (DNI en blanco)
                "SB-DC-02, D6, F2, H1, M1, E1, NO_MEDICO",      // d1 = F, d2 = V
                "SB-DC-03, D1, F4, H1, M1, E1, DATOS",          // d2 = F, d3 = V (fecha null)
                "SB-DC-04, D1, F3, H1, M1, E1, DATOS",          // d3 = F, d4 = V (día pasado)
                "SB-DC-05, D1, F2, H1, M5, E1, DATOS",          // d4 = F, d5 = V (motivo en blanco)
                "SB-DC-06, D1, F2, H1, M4, E1, DATOS",          // d5 = F, d6 = V (motivo largo)
                "SB-DC-07, D1, F2, H1, M1, E5, NO_ENCONTRADA",  // d6 = F, d7 = V (sin agenda)
                "SB-DC-08, D1, F2, H6, M1, E1, DATOS",          // d7 = F, d8 = V (hora null)
                "SB-DC-09, D1, F2, H3, M1, E1, DATOS",          // d8 = F, d9 = V (fuera de la agenda)
                "SB-DC-10, D1, F2, H5, M1, E1, DATOS",          // d9 = F, d10 = V (no alineada)
                "SB-DC-11, D1, F2, H1, M1, E2, OCUPADO",        // d10 = F, d11 = V (con cita)
                "SB-DC-12, D1, F2, H1, M1, E3, YA_BLOQUEADO",   // d11 = F, d12 = V (ya bloqueado)
                "SB-DC-13, D1, F2, H1, M1, E1, OK",             // d12 = F
        })
        @DisplayName("SB · cada decisión d1-d12 toma V y F (apartado 8.1)")
        void decisiones(String id, String d, String f, String h, String m, String e, String resultado) {
            comprobarSb(id, d, f, h, m, e, resultado);
        }
    }

    @Nested
    @DisplayName("SB · MC/DC")
    class McdcBloquear {

        @ParameterizedTest(name = "{0} · {1} → {2}")
        @CsvSource({
                "SB-MC-01, D3, DATOS",   // d1: C1 (null) = V
                "SB-MC-02, D4, DATOS",   // d1: C1 = F, C2 (en blanco) = V
                "SB-MC-03, D1, OK",      // d1: C1 = F, C2 = F
        })
        @DisplayName("SB · d1: dni == null || dni en blanco (apartado 9)")
        void dni(String id, String d, String resultado) {
            comprobarSb(id, d, "F2", "H1", "M1", "E1", resultado);
        }

        @ParameterizedTest(name = "{0} · {1} → {2}")
        @CsvSource({
                "SB-MC-04, M5, DATOS",   // d5: C1 (null) = V
                "SB-MC-05, M7, DATOS",   // d5: C1 = F, C2 (vacío tras recortar) = V
                "SB-MC-06, M1, OK",      // d5: C1 = F, C2 = F
        })
        @DisplayName("SB · d5: motivo == null || motivo vacío (apartado 9)")
        void motivo(String id, String m, String resultado) {
            comprobarSb(id, "D1", "F2", "H1", m, "E1", resultado);
        }

        @ParameterizedTest(name = "{0} · {1} → {2}")
        @CsvSource({
                "SB-MC-07, 08:30, DATOS",   // d9: C1 (antes del inicio) = V, C2 = F
                "SB-MC-08, 11:00, DATOS",   // d9: C1 = F, C2 (no antes del fin) = V
                "SB-MC-09, 10:00, OK",      // d9: C1 = F, C2 = F
        })
        @DisplayName("SB · d9: hora < inicio || hora >= fin (apartado 9)")
        void fueraDeAgenda(String id, String hora, String resultado) {
            comprobarSb(id, "D1", "F2", hora, "M1", "E1", resultado);
        }

        @ParameterizedTest(name = "{0} · {1} → {2}")
        @CsvSource({
                "SB-MC-10, 09:00:30, DATOS",            // d10: C1 (segundos) = V
                "SB-MC-11, 09:00:00.000000001, DATOS",  // d10: C1 = F, C2 (nanosegundos) = V
                "SB-MC-12, 09:10, DATOS",               // d10: C1 = F, C2 = F, C3 (resto de minutos) = V
                "SB-MC-13, 09:30, OK",                  // d10: las tres F
        })
        @DisplayName("SB · d10: segundos != 0 || nanos != 0 || minutos fuera de tramo (apartado 9)")
        void noAlineada(String id, String hora, String resultado) {
            comprobarSb(id, "D1", "F2", hora, "M1", "E1", resultado);
        }
    }

    @Nested
    @DisplayName("SB · Conjetura de errores")
    class ConjeturaBloquear {

        @Test
        @DisplayName("SB-CJ-01 · una cita que empieza a mitad de hueco (09:45) ocupa los huecos de 09:30 y 10:00")
        void citaAMitadDeHueco() {
            comprobarSb("SB-CJ-01", "D1", "F2", "09:30", "M1", "E6", "OCUPADO");
            comprobarSb("SB-CJ-02", "D1", "F2", "H7", "M1", "E6", "OCUPADO");
            comprobarSb("SB-CJ-03", "D1", "F2", "H2", "M1", "E6", "OK");
        }

        @Test
        @DisplayName("SB-CJ-04 · una cita cancelada deja libre su hueco")
        void citaCancelada() {
            comprobarSb("SB-CJ-04", "D1", "F2", "H1", "M1", "E4", "OK");
        }

        @Test
        @DisplayName("SB-CJ-05 · una cita realizada también ocupa el hueco")
        void citaRealizada() {
            Contexto ctx = new Contexto();
            ctx.agenda(MANANA);
            ctx.cita("C-R", MANANA, "09:00", EstadoCita.REALIZADA);

            assertThrows(HuecoOcupadoException.class,
                    () -> ctx.servicio.bloquearHueco(MEDICO, MANANA, LocalTime.of(9, 0), "Motivo"));
        }

        @Test
        @DisplayName("SB-CJ-06 · el bloqueo guarda el DNI normalizado y la sala de la agenda")
        void bloqueoGuardado() {
            Contexto ctx = new Contexto();
            ctx.agenda(MANANA);

            ctx.servicio.bloquearHueco(" 00000001r ", MANANA, LocalTime.of(10, 0), "Motivo");

            BloqueoHueco guardado = ctx.bloqueos.buscar(MEDICO, MANANA, LocalTime.of(10, 0)).orElseThrow();
            assertEquals(new BloqueoHueco(MEDICO, MANANA, LocalTime.of(10, 0), SALA, "Motivo"), guardado);
        }
    }

    // ---------------------------------------------------------------- SQ · consultarHuecos

    @Nested
    @DisplayName("SQ · consultarHuecos")
    class Consultar {

        @Test
        @DisplayName("SQ-EU-01 · agenda con huecos libres, ocupados, bloqueados y una cita cancelada")
        void estadosMezclados() {
            Contexto ctx = new Contexto();
            ctx.agenda(MANANA);
            ctx.cita("C-1", MANANA, "09:00", EstadoCita.ASIGNADA);
            ctx.cita("C-2", MANANA, "10:00", EstadoCita.CANCELADA);
            ctx.bloqueo(MANANA, "09:30");

            HuecosAgenda resultado = ctx.servicio.consultarHuecos(MEDICO, MANANA);

            assertEquals("09:00 OCUPADO, 09:30 BLOQUEADO, 10:00 LIBRE, 10:30 LIBRE", ctx.estados(MANANA));
            assertEquals("C-1", resultado.huecos().get(0).idCita());
            assertEquals("Bloqueo previo", resultado.huecos().get(1).motivo());
            assertNull(resultado.huecos().get(2).idCita());
            assertEquals(LocalTime.of(11, 0), resultado.huecos().get(3).horaFin());
        }

        @Test
        @DisplayName("SQ-EU-02 · se pueden consultar los huecos de un día pasado")
        void diaPasado() {
            Contexto ctx = new Contexto();
            ctx.agenda(AYER);

            assertEquals(4, ctx.servicio.consultarHuecos(MEDICO, AYER).huecos().size());
        }

        @ParameterizedTest(name = "{0} · {1} {2} → {3}")
        @CsvSource({
                "SQ-DC-01, D3, F2, DATOS",           // d1 = V
                "SQ-DC-02, D6, F2, NO_MEDICO",       // d2 = V
                "SQ-DC-03, D1, F4, DATOS",           // d3 = V
                "SQ-DC-04, D2, F1, NO_ENCONTRADA",   // d7 = V (no hay agenda HOY)
        })
        @DisplayName("SQ · decisiones de validación (apartado 8.2)")
        void decisiones(String id, String d, String f, String resultado) {
            Contexto ctx = new Contexto();
            ctx.agenda(MANANA);
            esperar(id, resultado, () -> ctx.servicio.consultarHuecos(dni(d), fecha(f)));
        }

        @Test
        @DisplayName("SQ-DC-05 · una cita de otra sala no ocupa el hueco (agenda.contiene = F)")
        void citaDeOtraSala() {
            Contexto ctx = new Contexto();
            ctx.agenda(MANANA);
            ctx.citas.guardar(new Cita("C-O", "SOL-O", "FICTICIO-002", "TAC", MANANA.atTime(9, 0), "SALA-2",
                    EstadoCita.ASIGNADA));

            assertEquals("09:00 LIBRE, 09:30 LIBRE, 10:00 LIBRE, 10:30 LIBRE", ctx.estados(MANANA));
        }

        @Test
        @DisplayName("SQ-DC-06 · un bloqueo de otro día no afecta")
        void bloqueoDeOtroDia() {
            Contexto ctx = new Contexto();
            ctx.agenda(MANANA);
            ctx.bloqueo(MANANA.plusDays(1), "09:00");

            assertEquals("09:00 LIBRE, 09:30 LIBRE, 10:00 LIBRE, 10:30 LIBRE", ctx.estados(MANANA));
        }
    }

    // ---------------------------------------------------------------- SU · desbloquearHueco

    @Nested
    @DisplayName("SU · desbloquearHueco")
    class Desbloquear {

        @Test
        @DisplayName("SU-EU-01 · desbloquear un hueco bloqueado lo deja libre")
        void desbloquear() {
            Contexto ctx = new Contexto();
            ctx.agenda(MANANA);
            ctx.bloqueo(MANANA, "10:30");

            Hueco hueco = ctx.servicio.desbloquearHueco(MEDICO, MANANA, LocalTime.of(10, 30));

            assertEquals(EstadoHueco.LIBRE, hueco.estado());
            assertEquals("09:00 LIBRE, 09:30 LIBRE, 10:00 LIBRE, 10:30 LIBRE", ctx.estados(MANANA));
        }

        @ParameterizedTest(name = "{0} · {1} {2} {3} → {4}")
        @CsvSource({
                "SU-DC-01, D4, F2, H1, DATOS",          // d1 = V
                "SU-DC-02, D6, F2, H1, NO_MEDICO",      // d2 = V
                "SU-DC-03, D1, F3, H1, DATOS",          // d4 = V (día pasado)
                "SU-DC-04, D1, F4, H1, DATOS",          // d3 = V
                "SU-DC-05, D1, F2, H6, DATOS",          // d8 = V
                "SU-DC-06, D1, F2, H4, DATOS",          // d9 = V
                "SU-DC-07, D1, F2, H5, DATOS",          // d10 = V
                "SU-DC-08, D1, F2, H7, NO_BLOQUEADO",   // d13 = V (hueco libre)
        })
        @DisplayName("SU · decisiones (apartado 8.3)")
        void decisiones(String id, String d, String f, String h, String resultado) {
            Contexto ctx = new Contexto();
            ctx.agenda(MANANA);
            ctx.agenda(AYER);
            esperar(id, resultado, () -> ctx.servicio.desbloquearHueco(dni(d), fecha(f), hora(h)));
        }

        @Test
        @DisplayName("SU-DC-09 · sin agenda ese día → AgendaNoEncontradaException")
        void sinAgenda() {
            Contexto ctx = new Contexto();
            assertThrows(AgendaNoEncontradaException.class,
                    () -> ctx.servicio.desbloquearHueco(MEDICO, MANANA, LocalTime.of(9, 0)));
        }

        @Test
        @DisplayName("SU-CJ-01 · desbloquear dos veces: la segunda vez el hueco ya no está bloqueado")
        void dosVeces() {
            Contexto ctx = new Contexto();
            ctx.agenda(MANANA);
            ctx.bloqueo(MANANA, "09:00");
            ctx.servicio.desbloquearHueco(MEDICO, MANANA, LocalTime.of(9, 0));

            assertThrows(HuecoNoBloqueadoException.class,
                    () -> ctx.servicio.desbloquearHueco(MEDICO, MANANA, LocalTime.of(9, 0)));
        }
    }

    // ---------------------------------------------------------------- SC · constructores

    @Nested
    @DisplayName("SC · Constructores")
    class Constructores {

        @ParameterizedTest(name = "{0} · falta {1}")
        @CsvSource({ "SC-EU-01, agendas", "SC-EU-02, citas", "SC-EU-03, bloqueos", "SC-EU-04, medicos",
                "SC-EU-05, reloj" })
        @DisplayName("SC · cada dependencia es obligatoria")
        void dependenciaNula(String id, String falta) {
            AgendaMedicoRepositorio agendas = "agendas".equals(falta) ? null : new AgendaMedicoRepositorioEnMemoria();
            CitaRepositorio citas = "citas".equals(falta) ? null : new CitaRepositorioEnMemoria();
            BloqueoHuecoRepositorio bloqueos = "bloqueos".equals(falta) ? null : new BloqueoHuecoRepositorioEnMemoria();
            RegistroMedicosSimulado medicos = "medicos".equals(falta) ? null : new RegistroMedicosSimulado();
            Clock reloj = "reloj".equals(falta) ? null : Clock.systemDefaultZone();

            assertThrows(NullPointerException.class,
                    () -> new ServicioHuecosAgendaImpl(agendas, citas, bloqueos, medicos, reloj), id);
        }

        @Test
        @DisplayName("SC-EU-06 · el constructor sin reloj usa el del sistema")
        void sinReloj() {
            AgendaMedicoRepositorioEnMemoria agendas = new AgendaMedicoRepositorioEnMemoria();
            LocalDate dentroDeUnAno = LocalDate.now().plusYears(1);
            agendas.guardar(new AgendaMedico(MEDICO, dentroDeUnAno, LocalTime.of(9, 0), LocalTime.of(10, 0), SALA));
            ServicioHuecosAgendaImpl servicio = new ServicioHuecosAgendaImpl(agendas, new CitaRepositorioEnMemoria(),
                    new BloqueoHuecoRepositorioEnMemoria(), new RegistroMedicosSimulado());

            assertEquals(List.of(EstadoHueco.BLOQUEADO, EstadoHueco.LIBRE),
                    List.of(servicio.bloquearHueco(MEDICO, dentroDeUnAno, LocalTime.of(9, 0), "M").estado(),
                            servicio.consultarHuecos(MEDICO, dentroDeUnAno).huecos().get(1).estado()));
        }
    }
}
