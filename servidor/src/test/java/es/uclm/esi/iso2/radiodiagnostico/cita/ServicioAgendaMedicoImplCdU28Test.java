package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas del servicio del CdU28 diseñadas en {@code docs/testing/CdU28-diseno-pruebas.md}
 * (unidades SD, SQ, SX y SC): each use, pairwise, valores límite, decisiones y MC/DC.
 *
 * <p>Los casos de SD y sus resultados esperados se leen de {@code /cdu28/sd-eachuse.csv} y
 * {@code /cdu28/sd-pairwise.csv}, generados con el oráculo a partir de las tablas 6.1 y 7.1
 * del diseño. Todos los DNI son ficticios (los médicos son los de {@link RegistroMedicosSimulado}).
 */
@DisplayName("CdU28 · Servicio de agendas de médicos (diseño de pruebas)")
class ServicioAgendaMedicoImplCdU28Test {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    static final LocalDate HOY = LocalDate.of(2027, 3, 15);
    static final LocalDate MANANA = HOY.plusDays(1);
    static final LocalDate AYER = HOY.minusDays(1);
    static final String MEDICO = "00000001R";
    static final String OTRO_MEDICO = "00000002W";

    /** Contexto de cada caso: repositorios en memoria y reloj fijo a las 10:00 de HOY. */
    static final class Contexto {
        final AgendaMedicoRepositorioEnMemoria agendas = new AgendaMedicoRepositorioEnMemoria();
        final CitaRepositorioEnMemoria citas = new CitaRepositorioEnMemoria();
        final ServicioAgendaMedicoImpl servicio = new ServicioAgendaMedicoImpl(agendas, citas,
                new RegistroMedicosSimulado(), Clock.fixed(HOY.atTime(10, 0).atZone(ZONA).toInstant(), ZONA));

        void agenda(String dni, LocalDate fecha, String inicio, String fin, String sala) {
            agendas.guardar(new AgendaMedico(dni, fecha, LocalTime.parse(inicio), LocalTime.parse(fin), sala));
        }

        void cita(String id, LocalDate fecha, String hora, String sala, EstadoCita estado) {
            citas.guardar(new Cita(id, "SOL-" + id, "FICTICIO-001", "Radiografía",
                    LocalDateTime.of(fecha, LocalTime.parse(hora)), sala, estado));
        }

        /** "HH:mm-HH:mm SALA" de la agenda guardada, o "-" si no hay. */
        String guardada(LocalDate fecha) {
            return agendas.buscar(MEDICO, fecha)
                    .map(a -> a.horaInicio() + "-" + a.horaFin() + " " + a.sala()).orElse("-");
        }
    }

    // ---------------------------------------------------------------- SD · definirAgenda

    /** Un caso de SD escrito con los códigos del apartado 4.1. */
    static void comprobarSd(String id, String d, String f, String i, String h, String l, String o, String a,
                            String resultado, String agenda) {
        Contexto ctx = new Contexto();
        LocalDate fecha = fecha(f);
        LocalDate dia = fecha == null ? MANANA : fecha;
        otra(ctx, o, dia);
        anterior(ctx, a, dia);
        Runnable llamada = () -> ctx.servicio.definirAgenda(dni(d), fecha, hora(i, "I"), hora(h, "H"), sala(l));

        esperar(id, resultado, llamada);
        assertEquals(agenda.replace("S".repeat(50), "S50"), ctx.guardada(dia).replace("S".repeat(50), "S50"),
                id + ": agenda guardada");
    }

    static void esperar(String id, String resultado, Runnable llamada) {
        switch (resultado) {
            case "OK" -> llamada.run();
            case "DATOS" -> assertThrows(DatosAgendaInvalidosException.class, llamada::run, id);
            case "HORARIO" -> assertThrows(FueraDeHorarioException.class, llamada::run, id);
            case "NO_MEDICO" -> assertThrows(UsuarioNoMedicoException.class, llamada::run, id);
            case "CONFLICTO" -> assertThrows(AgendaEnConflictoException.class, llamada::run, id);
            case "NO_ENCONTRADA" -> assertThrows(AgendaNoEncontradaException.class, llamada::run, id);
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

    /** Valores de I (inicio) y H (fin) del apartado 4.1; también admite una hora escrita directamente. */
    static LocalTime hora(String codigo, String variable) {
        String texto = switch (codigo) {
            case "I1" -> "08:00";
            case "I2" -> "07:30";
            case "I3", "H5" -> "09:00";
            case "I4", "H4" -> null;
            case "I5" -> "09:15";
            case "H1" -> "20:00";
            case "H2" -> "20:30";
            case "H3" -> "14:00";
            case "H6" -> "08:30";
            case "H7" -> "14:45";
            default -> codigo;
        };
        return texto == null ? null : LocalTime.parse(texto);
    }

    static String sala(String l) {
        return switch (l) {
            case "L1" -> "SALA-1";
            case "L2" -> " SALA-1 ";
            case "L3" -> null;
            case "L4" -> "";
            case "L5" -> " ";
            case "L6" -> "S".repeat(50);
            case "L7" -> "S".repeat(51);
            case "L8" -> "S".repeat(49);
            case "L9" -> " " + "S".repeat(50) + " ";
            default -> throw new IllegalArgumentException(l);
        };
    }

    /** O: agenda de otro médico el mismo día. */
    static void otra(Contexto ctx, String o, LocalDate dia) {
        switch (o) {
            case "O1" -> { }
            case "O2" -> ctx.agenda(OTRO_MEDICO, dia, "10:00", "12:00", "SALA-1");
            case "O3" -> ctx.agenda(OTRO_MEDICO, dia, "14:00", "16:00", "SALA-1");
            case "O4" -> ctx.agenda(OTRO_MEDICO, dia, "09:00", "14:00", "SALA-2");
            case "O5" -> ctx.agenda(OTRO_MEDICO, dia, "10:00", "12:00", "sala-1");
            case "O6" -> ctx.agenda(OTRO_MEDICO, dia.plusDays(1), "09:00", "14:00", "SALA-1");
            default -> throw new IllegalArgumentException(o);
        }
    }

    /** A: agenda anterior del médico (SALA-1 09:00-14:00) y una cita a las 13:30 en SALA-1. */
    static void anterior(Contexto ctx, String a, LocalDate dia) {
        if (a.equals("A1")) {
            return;
        }
        ctx.agenda(MEDICO, dia, "09:00", "14:00", "SALA-1");
        EstadoCita estado = switch (a) {
            case "A2" -> null;
            case "A3" -> EstadoCita.ASIGNADA;
            case "A4" -> EstadoCita.CONFIRMADA;
            case "A5" -> EstadoCita.CANCELADA;
            case "A6" -> EstadoCita.REALIZADA;
            default -> throw new IllegalArgumentException(a);
        };
        if (estado != null) {
            ctx.cita("CITA-1", dia, "13:30", "SALA-1", estado);
        }
    }

    @Nested
    @DisplayName("SD · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0} · {1} {2} {3} {4} {5} {6} {7} → {8}")
        @CsvFileSource(resources = "/cdu28/sd-eachuse.csv", numLinesToSkip = 1, encoding = "UTF-8")
        @DisplayName("SD · each use (apartado 6.1)")
        void eachUse(String id, String d, String f, String i, String h, String l, String o, String a,
                     String resultado, String agenda) {
            comprobarSd(id, d, f, i, h, l, o, a, resultado, agenda);
        }
    }

    @Nested
    @DisplayName("SD · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0} · {1} {2} {3} {4} {5} {6} {7} → {8}")
        @CsvFileSource(resources = "/cdu28/sd-pairwise.csv", numLinesToSkip = 1, encoding = "UTF-8")
        @DisplayName("SD · pairwise (apartado 7.1, comprobado con PICT)")
        void pairwise(String id, String d, String f, String i, String h, String l, String o, String a,
                      String resultado, String agenda) {
            comprobarSd(id, d, f, i, h, l, o, a, resultado, agenda);
        }
    }

    @Nested
    @DisplayName("SD · Valores límite")
    class ValoresLimite {

        @ParameterizedTest(name = "{0} · {1}-{2} → {3}")
        @CsvSource({
                "SD-VL-01, 07:59, 14:00, HORARIO",   // apertura - 1 min
                "SD-VL-02, 08:00, 14:00, OK",        // apertura
                "SD-VL-03, 08:01, 14:00, DATOS",     // apertura + 1 min (fuera de tramo)
                "SD-VL-04, 09:00, 19:59, DATOS",     // cierre - 1 min (fuera de tramo)
                "SD-VL-05, 09:00, 20:00, OK",        // cierre
                "SD-VL-06, 09:00, 20:01, HORARIO",   // cierre + 1 min
                "SD-VL-07, 09:00, 09:30, OK",        // franja mínima (un tramo)
                "SD-VL-08, 09:00, 09:00, DATOS",     // franja vacía
                "SD-VL-09, 09:30, 09:00, DATOS",     // franja al revés
                "SD-VL-10, 19:30, 20:00, OK",        // último tramo del día
                "SD-VL-11, 09:00:30, 14:00, DATOS",  // segundos (conjetura de errores)
        })
        @DisplayName("SD · horas (apartado 4.1)")
        void horas(String id, String inicio, String fin, String resultado) {
            Contexto ctx = new Contexto();
            esperar(id, resultado, () -> ctx.servicio.definirAgenda(MEDICO, MANANA, LocalTime.parse(inicio),
                    LocalTime.parse(fin), "SALA-1"));
            assertEquals(resultado.equals("OK") ? LocalTime.parse(inicio) + "-" + LocalTime.parse(fin) + " SALA-1"
                    : "-", ctx.guardada(MANANA), id);
        }

        @ParameterizedTest(name = "{0} · sala {1} → {2}")
        @CsvSource({
                "SD-VL-12, L8, OK",      // 49 caracteres
                "SD-VL-13, L6, OK",      // 50 (límite)
                "SD-VL-14, L7, DATOS",   // 51
                "SD-VL-15, L9, OK",      // 50 con espacios alrededor: se recortan antes de contar
        })
        @DisplayName("SD · longitud de la sala (apartado 4.1)")
        void sala(String id, String l, String resultado) {
            Contexto ctx = new Contexto();
            esperar(id, resultado, () -> ctx.servicio.definirAgenda(MEDICO, MANANA, LocalTime.of(9, 0),
                    LocalTime.of(14, 0), ServicioAgendaMedicoImplCdU28Test.sala(l)));
            assertEquals(resultado.equals("OK") ? "09:00-14:00 " + ServicioAgendaMedicoImplCdU28Test.sala(l).trim()
                    : "-", ctx.guardada(MANANA), id);
        }

        @ParameterizedTest(name = "{0} · fecha {1} → {2}")
        @CsvSource({
                "SD-VL-16, F3, DATOS",   // ayer
                "SD-VL-17, F1, OK",      // hoy (límite)
                "SD-VL-18, F2, OK",      // mañana
        })
        @DisplayName("SD · fecha (apartado 4.1)")
        void fecha(String id, String f, String resultado) {
            comprobarSd(id, "D1", f, "I3", "H3", "L1", "O1", "A1", resultado,
                    resultado.equals("OK") ? "09:00-14:00 SALA-1" : "-");
        }

        @ParameterizedTest(name = "{0} · cita a las {1}, franja {2}-{3} → {4}")
        @CsvSource({
                "SD-VL-19, 13:30, 09:00, 14:00, OK",        // la cita acaba justo en el fin
                "SD-VL-20, 13:30, 09:00, 13:30, CONFLICTO", // la cita empieza en el nuevo fin
                "SD-VL-21, 09:00, 09:00, 14:00, OK",        // la cita empieza justo en el inicio
                "SD-VL-22, 09:00, 09:30, 14:00, CONFLICTO", // el nuevo inicio deja fuera la cita
        })
        @DisplayName("SD · cita en el borde de la franja al modificar (apartado 4.1)")
        void bordeDeCita(String id, String hora, String inicio, String fin, String resultado) {
            Contexto ctx = new Contexto();
            ctx.agenda(MEDICO, MANANA, "09:00", "14:00", "SALA-1");
            ctx.cita("CITA-1", MANANA, hora, "SALA-1", EstadoCita.ASIGNADA);
            esperar(id, resultado, () -> ctx.servicio.definirAgenda(MEDICO, MANANA, LocalTime.parse(inicio),
                    LocalTime.parse(fin), "SALA-1"));
            assertEquals(resultado.equals("OK") ? inicio + "-" + fin + " SALA-1" : "09:00-14:00 SALA-1",
                    ctx.guardada(MANANA), id);
        }
    }

    @Nested
    @DisplayName("SD · Decisiones y MC/DC")
    class Decisiones {

        @ParameterizedTest(name = "{0} · {1} {2} {3} {4} {5} {6} {7} → {8}")
        @CsvSource({
                // d1 = A || B en el DNI (A: es null; B: está en blanco)
                "SD-MC-01, D3, F2, I3, H3, L1, O1, A1, DATOS",     // A=V        -> V
                "SD-MC-02, D5, F2, I3, H3, L1, O1, A1, DATOS",     // A=F, B=V   -> V
                "SD-MC-03, D1, F2, I3, H3, L1, O1, A1, OK",        // A=F, B=F   -> F
                // d2 = no es médico
                "SD-DC-01, D6, F2, I3, H3, L1, O1, A1, NO_MEDICO", // V
                // d5 = A || B en las horas (A: inicio null; B: fin null)
                "SD-MC-04, D1, F2, I4, H3, L1, O1, A1, DATOS",     // A=V        -> V
                "SD-MC-05, D1, F2, I3, H4, L1, O1, A1, DATOS",     // A=F, B=V   -> V
                // d7 = A || B en el horario (A: inicio < 08:00; B: fin > 20:00)
                "SD-MC-06, D1, F2, I2, H3, L1, O1, A1, HORARIO",   // A=V, B=F   -> V
                "SD-MC-07, D1, F2, I1, H2, L1, O1, A1, HORARIO",   // A=F, B=V   -> V
                "SD-MC-08, D1, F2, I1, H1, L1, O1, A1, OK",        // A=F, B=F   -> F
                // d8 = A || B en los tramos (A: inicio fuera de tramo; B: fin fuera de tramo)
                "SD-MC-09, D1, F2, I5, H3, L1, O1, A1, DATOS",     // A=V, B=F   -> V
                "SD-MC-10, D1, F2, I3, H7, L1, O1, A1, DATOS",     // A=F, B=V   -> V
                // d9 = A || B en la sala (A: null; B: en blanco)
                "SD-MC-11, D1, F2, I3, H3, L3, O1, A1, DATOS",     // A=V        -> V
                "SD-MC-12, D1, F2, I3, H3, L5, O1, A1, DATOS",     // A=F, B=V   -> V
                // d11 = A && B (A: otro médico; B: se solapa)
                "SD-MC-13, D1, F2, I3, H3, L1, O2, A1, CONFLICTO", // A=V, B=V   -> V
                "SD-MC-14, D1, F2, I3, H3, L1, O4, A1, OK",        // A=V, B=F   -> F
                "SD-MC-15, D1, F2, I3, H3, L1, O6, A1, OK",        // otra agenda de otro día: no se compara
                // d12 = hay agenda anterior; d13 = deja fuera citas activas
                "SD-DC-02, D1, F2, I3, H6, L1, O1, A2, DATOS",     // H6 08:30 es anterior a 09:00
                "SD-DC-03, D1, F2, I1, H1, L1, O1, A2, OK",        // d12 V, d13 F (sin citas)
                "SD-DC-04, D1, F2, I3, H3, L1, O1, A4, OK",        // d12 V, d13 F (la cita sigue dentro)
        })
        @DisplayName("SD · decisiones d1-d13 (apartados 8 y 9)")
        void decisiones(String id, String d, String f, String i, String h, String l, String o, String a,
                        String resultado) {
            String agenda = !resultado.equals("OK") ? (a.equals("A1") ? "-" : "09:00-14:00 SALA-1")
                    : hora(i, "I") + "-" + hora(h, "H") + " " + sala(l).trim();
            comprobarSd(id, d, f, i, h, l, o, a, resultado, agenda);
        }

        @Test
        @DisplayName("SD-DC-05 · el médico modifica su propia agenda: no choca consigo mismo")
        void mismaAgenda() {
            Contexto ctx = new Contexto();
            ctx.agenda(MEDICO, MANANA, "09:00", "14:00", "SALA-1");
            ctx.servicio.definirAgenda(MEDICO, MANANA, LocalTime.of(10, 0), LocalTime.of(12, 0), "SALA-1");
            assertEquals("10:00-12:00 SALA-1", ctx.guardada(MANANA));
            assertEquals(1, ctx.agendas.buscarPorFecha(MANANA).size(), "sigue habiendo una sola agenda");
        }

        @Test
        @DisplayName("SD-DC-06 · cambiar de sala deja fuera las citas activas de la sala anterior")
        void cambioDeSala() {
            Contexto ctx = new Contexto();
            ctx.agenda(MEDICO, MANANA, "09:00", "14:00", "SALA-1");
            ctx.cita("CITA-1", MANANA, "10:00", "SALA-1", EstadoCita.CONFIRMADA);
            assertThrows(AgendaEnConflictoException.class, () -> ctx.servicio.definirAgenda(MEDICO, MANANA,
                    LocalTime.of(9, 0), LocalTime.of(14, 0), "SALA-2"));
        }

        @Test
        @DisplayName("SD-DC-07 · una cita activa fuera de la agenda anterior no impide modificarla")
        void citaFueraDeLaAnterior() {
            Contexto ctx = new Contexto();
            ctx.agenda(MEDICO, MANANA, "09:00", "14:00", "SALA-1");
            ctx.cita("CITA-1", MANANA, "16:00", "SALA-1", EstadoCita.ASIGNADA);
            ctx.servicio.definirAgenda(MEDICO, MANANA, LocalTime.of(10, 0), LocalTime.of(12, 0), "SALA-1");
            assertEquals("10:00-12:00 SALA-1", ctx.guardada(MANANA));
        }
    }

    // ---------------------------------------------------------------- SQ · consultarAgenda

    @Nested
    @DisplayName("SQ · Each use, decisiones y valores límite")
    class Consultar {

        @ParameterizedTest(name = "{0} · {1} {2} → {3}")
        @CsvSource({
                "SQ-EU-01, D1, F2, OK",
                "SQ-EU-02, D2, F2, OK",             // DNI con espacios y minúsculas
                "SQ-EU-03, D3, F2, DATOS",
                "SQ-EU-04, D5, F2, DATOS",
                "SQ-EU-05, D6, F2, NO_MEDICO",
                "SQ-EU-06, D1, F4, DATOS",
                "SQ-EU-07, D1, F3, OK",             // los días pasados se pueden consultar
                "SQ-EU-08, D1, F1, NO_ENCONTRADA",  // ese día no tiene agenda
        })
        @DisplayName("SQ · each use (apartado 6.2)")
        void eachUse(String id, String d, String f, String resultado) {
            Contexto ctx = new Contexto();
            ctx.agenda(MEDICO, MANANA, "09:00", "14:00", "SALA-1");
            ctx.agenda(MEDICO, AYER, "09:00", "14:00", "SALA-1");
            esperar(id, resultado, () -> ctx.servicio.consultarAgenda(dni(d), fecha(f)));
        }

        @Test
        @DisplayName("SQ-DC-01 · solo las citas no canceladas de la sala y la franja, ordenadas por hora")
        void filtraYOrdena() {
            Contexto ctx = new Contexto();
            ctx.agenda(MEDICO, MANANA, "09:00", "14:00", "SALA-1");
            ctx.cita("C-1330", MANANA, "13:30", "SALA-1", EstadoCita.REALIZADA);   // dentro (límite)
            ctx.cita("C-0900", MANANA, "09:00", "sala-1", EstadoCita.ASIGNADA);    // dentro (límite, sala en minúsculas)
            ctx.cita("C-1000", MANANA, "10:00", "SALA-1", EstadoCita.CANCELADA);   // cancelada
            ctx.cita("C-0830", MANANA, "08:30", "SALA-1", EstadoCita.ASIGNADA);    // antes del inicio
            ctx.cita("C-1345", MANANA, "13:45", "SALA-1", EstadoCita.ASIGNADA);    // acaba después del fin
            ctx.cita("C-SALA2", MANANA, "11:00", "SALA-2", EstadoCita.CONFIRMADA); // otra sala
            ctx.cita("C-OTRO", HOY, "11:00", "SALA-1", EstadoCita.CONFIRMADA);     // otro día

            AgendaDia dia = ctx.servicio.consultarAgenda(MEDICO, MANANA);

            assertEquals(List.of("C-0900", "C-1330"), dia.citas().stream().map(Cita::id).toList());
            assertEquals("SALA-1", dia.agenda().sala());
        }
    }

    // ---------------------------------------------------------------- SX · cerrarAgenda

    @Nested
    @DisplayName("SX · Each use y decisiones")
    class Cerrar {

        @ParameterizedTest(name = "{0} · {1} {2} cita {3} → {4}")
        @CsvSource({
                "SX-EU-01, D1, F2, NINGUNA, OK",
                "SX-EU-02, D2, F2, NINGUNA, OK",
                "SX-EU-03, D4, F2, NINGUNA, DATOS",
                "SX-EU-04, D6, F2, NINGUNA, NO_MEDICO",
                "SX-EU-05, D1, F4, NINGUNA, DATOS",
                "SX-EU-06, D1, F3, NINGUNA, DATOS",          // día pasado
                "SX-EU-07, D1, F1, NINGUNA, NO_ENCONTRADA",  // hoy no tiene agenda
                "SX-DC-01, D1, F2, ASIGNADA, CONFLICTO",
                "SX-DC-02, D1, F2, CONFIRMADA, CONFLICTO",
                "SX-DC-03, D1, F2, CANCELADA, OK",
                "SX-DC-04, D1, F2, REALIZADA, OK",
                "SX-DC-05, D1, F2, FUERA, OK",               // cita ASIGNADA fuera de la franja
        })
        @DisplayName("SX · each use y decisiones (apartados 6.2 y 8)")
        void cerrar(String id, String d, String f, String cita, String resultado) {
            Contexto ctx = new Contexto();
            ctx.agenda(MEDICO, MANANA, "09:00", "14:00", "SALA-1");
            ctx.agenda(MEDICO, AYER, "09:00", "14:00", "SALA-1");
            switch (cita) {
                case "NINGUNA" -> { }
                case "FUERA" -> ctx.cita("CITA-1", MANANA, "15:00", "SALA-1", EstadoCita.ASIGNADA);
                default -> ctx.cita("CITA-1", MANANA, "10:00", "SALA-1", EstadoCita.valueOf(cita));
            }

            esperar(id, resultado, () -> ctx.servicio.cerrarAgenda(dni(d), fecha(f)));

            boolean cerrada = resultado.equals("OK") && f.equals("F2");
            assertEquals(cerrada ? "-" : "09:00-14:00 SALA-1", ctx.guardada(MANANA), id);
        }
    }

    // ---------------------------------------------------------------- SC · constructores

    @Nested
    @DisplayName("SC · Each use (constructores)")
    class Constructores {

        @ParameterizedTest(name = "{0} · nulo: {1}")
        @CsvSource({"SC-EU-01, agendas", "SC-EU-02, citas", "SC-EU-03, medicos", "SC-EU-04, reloj"})
        @DisplayName("SC · cualquier dependencia nula lanza NullPointerException")
        void nulos(String id, String nulo) {
            assertThrows(NullPointerException.class, () -> new ServicioAgendaMedicoImpl(
                    nulo.equals("agendas") ? null : new AgendaMedicoRepositorioEnMemoria(),
                    nulo.equals("citas") ? null : new CitaRepositorioEnMemoria(),
                    nulo.equals("medicos") ? null : new RegistroMedicosSimulado(),
                    nulo.equals("reloj") ? null : Clock.systemDefaultZone()), id);
        }

        @Test
        @DisplayName("SC-EU-05 · el constructor sin reloj usa el del sistema")
        void sinReloj() {
            ServicioAgendaMedicoImpl servicio = new ServicioAgendaMedicoImpl(new AgendaMedicoRepositorioEnMemoria(),
                    new CitaRepositorioEnMemoria(), new RegistroMedicosSimulado());
            assertEquals("SALA-1", servicio.definirAgenda(MEDICO, LocalDate.now().plusDays(1),
                    LocalTime.of(9, 0), LocalTime.of(10, 0), "SALA-1").sala());
        }
    }
}
