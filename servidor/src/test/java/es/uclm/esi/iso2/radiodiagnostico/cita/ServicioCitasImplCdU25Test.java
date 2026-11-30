package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudPrueba;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudRepositorioEnMemoria;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU25, unidades SA, SL y SC. Diseño: docs/testing/CdU25-diseno-pruebas.md.
 * Solo están los casos que no cubre (o cubre en parte) {@link ServicioCitasImplTest}.
 */
@DisplayName("CdU25 · ServicioCitasImpl")
class ServicioCitasImplCdU25Test {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    /** H: "ahora" en todas las pruebas, 16/11/2026 a las 10:00. */
    static final LocalDateTime H = LocalDateTime.of(2026, 11, 16, 10, 0);

    private static final Map<String, String> TEXTOS = new HashMap<>();
    private static final Map<String, LocalDateTime> FECHAS = new HashMap<>();

    static {
        TEXTOS.put("I1", "SOL-001");
        TEXTOS.put("I2", " SOL-001 ");
        TEXTOS.put("I3", null);
        TEXTOS.put("I4", "");
        TEXTOS.put("I5", " ");
        TEXTOS.put("I6", "SOL-999");
        TEXTOS.put("I7", "sol-001");
        TEXTOS.put("S1", "SALA-RX-1");
        TEXTOS.put("S2", "A");
        TEXTOS.put("S3", "S".repeat(254));
        TEXTOS.put("S4", "S".repeat(255));
        TEXTOS.put("S5", "S".repeat(256));
        TEXTOS.put("S6", null);
        TEXTOS.put("S7", "");
        TEXTOS.put("S8", " ");
        TEXTOS.put("S9", " SALA-RX-1 ");
        TEXTOS.put("S10", "sala-rx-1");
        FECHAS.put("F1", H.plusDays(1));
        FECHAS.put("F2", H.plusMinutes(1));
        FECHAS.put("F3", H.plusNanos(1));
        FECHAS.put("F4", H);
        FECHAS.put("F5", H.minusNanos(1));
        FECHAS.put("F6", H.minusDays(1));
        FECHAS.put("F7", null);
        FECHAS.put("F8", LocalDateTime.of(9999, 12, 31, 23, 59));
    }

    // ------------------------------------------------------------------ SA · each use

    @Nested
    @DisplayName("SA y SL · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SA-EU-01 a SA-EU-06: asignaciones válidas")
        @CsvSource(delimiter = '|', value = {
                "SA-EU-02 | I2 E1 F2 S2 O2 R1 | OK",
                "SA-EU-03 | I1 E1 F3 S3 O3 R1 | OK",
                "SA-EU-04 | I1 E1 F8 S4 O4 R1 | OK",
                "SA-EU-05 (PF-1) | I1 E1 F1 S9 O1 R1 | OK",
                "SA-EU-06 | I1 E1 F1 S10 O1 R1 | OK"})
        void asignacionesValidasEachUse(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SA-EU-07 a SA-EU-22: un solo valor que impide asignar")
        @CsvSource(delimiter = '|', value = {
                "SA-EU-07 = SA-DC-03 = SA-MC-01 | I3 E1 F1 S1 O1 R1 | DI(idSolicitud)",
                "SA-EU-08 | I4 E1 F1 S1 O1 R1 | DI(idSolicitud)",
                "SA-EU-09 = SA-MC-02 | I5 E1 F1 S1 O1 R1 | DI(idSolicitud)",
                "SA-EU-10 = SA-DC-06 | I6 E1 F1 S1 O1 R1 | NOENC",
                "SA-EU-11 | I7 E1 F1 S1 O1 R1 | NOENC",
                "SA-EU-12 = SA-DC-07 | I1 E2 F1 S1 O1 R1 | NOPEND",
                "SA-EU-13 = SA-DC-05 | I1 E1 F4 S1 O1 R1 | DI(fechaHora)",
                "SA-EU-14 | I1 E1 F5 S1 O1 R1 | DI(fechaHora)",
                "SA-EU-15 | I1 E1 F6 S1 O1 R1 | DI(fechaHora)",
                "SA-EU-16 = SA-DC-04 | I1 E1 F7 S1 O1 R1 | DI(fechaHora)",
                "SA-EU-18 = SA-MC-04 | I1 E1 F1 S6 O1 R1 | DI(sala)",
                "SA-EU-19 | I1 E1 F1 S7 O1 R1 | DI(sala)",
                "SA-EU-20 = SA-MC-05 | I1 E1 F1 S8 O1 R1 | DI(sala)",
                "SA-EU-21 = SA-DC-08 | I1 E1 F1 S1 O2 R1 | HUECO",
                "SA-EU-22 (PF-1) | I1 E1 F1 S9 O2 R1 | HUECO"})
        void unValorQueImpideAsignarEachUse(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SA-EU-24 a SA-EU-27: fallos de los repositorios")
        @CsvSource(delimiter = '|', value = {
                "SA-EU-24 | I1 E1 F1 S1 O1 R2 | ISE",
                "SA-EU-25 (PF-3) | I1 E1 F1 S1 O1 R3 | ISE",
                "SA-EU-26 | I1 E1 F1 S1 O1 R4 | ISE",
                "SA-EU-27 | I1 E1 F1 S1 O1 R5 | ISE"})
        void fallosDeLosRepositoriosEachUse(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @Test
        @DisplayName("SA-EU-28 = SA-DC-02: datos null")
        void datosNulos() {
            Escenario escenario = new Escenario("E1", "O1", "R1", null);
            assertThrows(DatosAsignacionInvalidosException.class, () -> escenario.servicio.asignarCita(null));
            escenario.comprobarQueNoCambiaNada();
        }

        @Disabled("PF-2: pendiente de decisión del equipo, ver apartado 11")
        @Test
        @DisplayName("SA-EU-17 · Posible fallo PF-2: sala de 256 caracteres")
        void posibleFalloPf2EachUse() {
            comprobar("SA-EU-17", "I1 E1 F1 S5 O1 R1", "DI(sala)");
        }

        @Disabled("PF-4: pendiente de decisión del equipo, ver apartado 11")
        @Test
        @DisplayName("SA-EU-23 · Posible fallo PF-4: sala ocupada pedida en minúsculas")
        void posibleFalloPf4EachUse() {
            comprobar("SA-EU-23", "I1 E1 F1 S10 O2 R1", "HUECO");
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SL-EU-01 a SL-EU-05: solicitudes pendientes por prioridad")
        @CsvSource(delimiter = '|', value = {
                "SL-EU-01 | L1 | ''",
                "SL-EU-02 | L2 | SOL-A",
                "SL-EU-03 | L3 | SOL-U SOL-P SOL-O",
                "SL-EU-04 | L4 | SOL-U SOL-O",
                "SL-EU-05 | L5 | SOL-U1 SOL-U2 SOL-O"})
        void listarPendientesEachUse(String id, String estado, String esperado) {
            SolicitudRepositorioEnMemoria solicitudes = new SolicitudRepositorioEnMemoria();
            switch (estado) {
                case "L1" -> { }
                case "L2" -> solicitudes.guardar(solicitud("SOL-A", PrioridadSolicitud.ORDINARIO, EstadoSolicitud.PENDIENTE));
                case "L3" -> {
                    solicitudes.guardar(solicitud("SOL-O", PrioridadSolicitud.ORDINARIO, EstadoSolicitud.PENDIENTE));
                    solicitudes.guardar(solicitud("SOL-U", PrioridadSolicitud.URGENTE, EstadoSolicitud.PENDIENTE));
                    solicitudes.guardar(solicitud("SOL-P", PrioridadSolicitud.PREFERENTE, EstadoSolicitud.PENDIENTE));
                }
                case "L4" -> {
                    solicitudes.guardar(solicitud("SOL-O", PrioridadSolicitud.ORDINARIO, EstadoSolicitud.PENDIENTE));
                    solicitudes.guardar(solicitud("SOL-C", PrioridadSolicitud.URGENTE, EstadoSolicitud.CITADA));
                    solicitudes.guardar(solicitud("SOL-U", PrioridadSolicitud.URGENTE, EstadoSolicitud.PENDIENTE));
                }
                case "L5" -> {
                    solicitudes.guardar(solicitud("SOL-O", PrioridadSolicitud.ORDINARIO, EstadoSolicitud.PENDIENTE));
                    solicitudes.guardar(solicitud("SOL-U1", PrioridadSolicitud.URGENTE, EstadoSolicitud.PENDIENTE));
                    solicitudes.guardar(solicitud("SOL-U2", PrioridadSolicitud.URGENTE, EstadoSolicitud.PENDIENTE));
                }
                default -> fail("Estado desconocido: " + estado);
            }
            ServicioCitasImpl servicio = new ServicioCitasImpl(solicitudes, new CitaRepositorioEnMemoria(), reloj());

            List<String> ids = servicio.listarSolicitudesPendientes().stream().map(SolicitudPrueba::id).toList();

            List<String> esperados = esperado.isBlank() ? List.of() : Arrays.asList(esperado.split(" "));
            assertEquals(esperados, ids, id);
        }

        @Test
        @DisplayName("SL-EU-06: el repositorio de solicitudes falla")
        void listarConRepositorioQueFalla() {
            SolicitudRepositorioEnMemoria solicitudes = new SolicitudRepositorioEnMemoria() {
                @Override
                public List<SolicitudPrueba> buscarPorEstado(EstadoSolicitud estado) {
                    throw new IllegalStateException("MySQL caído");
                }
            };
            ServicioCitasImpl servicio = new ServicioCitasImpl(solicitudes, new CitaRepositorioEnMemoria(), reloj());

            assertThrows(IllegalStateException.class, servicio::listarSolicitudesPendientes);
        }
    }

    // ------------------------------------------------------------------ SA · pairwise

    @Nested
    @DisplayName("SA y SC · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SA-PW-001 a SA-PW-080")
        @CsvFileSource(resources = "/cdu25/sa-pairwise.csv", delimiter = '|')
        void paresPairwise(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @Disabled("PF-2: pendiente de decisión del equipo, ver apartado 11")
        @ParameterizedTest(name = "{0}")
        @DisplayName("Pares cuyo único dato inválido es la sala de 256 caracteres (PF-2)")
        @CsvSource(delimiter = '|', value = {
                "SA-PW-055 | I6 E1 F2 S5 O1 R3 | DI(sala)",
                "SA-PW-065 | I7 E1 F3 S5 O1 R4 | DI(sala)"})
        void posiblesFallosPf2Pairwise(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SC-PW-01 a SC-PW-04: constructor con reloj")
        @CsvSource(delimiter = '|', value = {
                "SC-PW-01 | V V V | OK",
                "SC-PW-02 | V N N | NPE",
                "SC-PW-03 | N V N | NPE",
                "SC-PW-04 | N N V | NPE"})
        void constructorPairwise(String id, String entradas, String esperado) {
            String[] v = entradas.split(" ");
            SolicitudRepositorioEnMemoria solicitudes = v[0].equals("V") ? new SolicitudRepositorioEnMemoria() : null;
            CitaRepositorioEnMemoria citas = v[1].equals("V") ? new CitaRepositorioEnMemoria() : null;
            Clock reloj = v[2].equals("V") ? reloj() : null;
            if (esperado.equals("NPE")) {
                assertThrows(NullPointerException.class, () -> new ServicioCitasImpl(solicitudes, citas, reloj), id);
            } else {
                assertTrue(new ServicioCitasImpl(solicitudes, citas, reloj).listarSolicitudesPendientes().isEmpty());
            }
        }
    }

    // ------------------------------------------------------------------ SC · each use (constructor sin reloj)

    @Nested
    @DisplayName("SC · Each use")
    class Constructores {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SC-EU-02 a SC-EU-04: cada dependencia es obligatoria")
        @CsvSource(delimiter = '|', value = {"SC-EU-02 | N V V", "SC-EU-03 | V N V", "SC-EU-04 | V V N"})
        void cadaDependenciaEsObligatoria(String id, String entradas) {
            String[] v = entradas.split(" ");
            SolicitudRepositorioEnMemoria solicitudes = v[0].equals("V") ? new SolicitudRepositorioEnMemoria() : null;
            CitaRepositorioEnMemoria citas = v[1].equals("V") ? new CitaRepositorioEnMemoria() : null;
            Clock reloj = v[2].equals("V") ? reloj() : null;
            assertThrows(NullPointerException.class, () -> new ServicioCitasImpl(solicitudes, citas, reloj), id);
        }

        @Test
        @DisplayName("SC-EU-05: el constructor sin reloj usa la hora del sistema")
        void constructorSinRelojUsaLaHoraDelSistema() {
            SolicitudRepositorioEnMemoria solicitudes = new SolicitudRepositorioEnMemoria();
            solicitudes.guardar(solicitud("SOL-001", PrioridadSolicitud.ORDINARIO, EstadoSolicitud.PENDIENTE));
            ServicioCitasImpl servicio = new ServicioCitasImpl(solicitudes, new CitaRepositorioEnMemoria());

            assertThrows(DatosAsignacionInvalidosException.class, () -> servicio.asignarCita(
                    new DatosAsignacionCita("SOL-001", LocalDateTime.now().minusMinutes(1), "SALA-RX-1")));
            assertEquals("SOL-001", servicio.asignarCita(new DatosAsignacionCita(
                    "SOL-001", LocalDateTime.now().plusDays(1), "SALA-RX-1")).idSolicitud());
        }

        @Test
        @DisplayName("SC-EU-06 y SC-EU-07: el constructor sin reloj también exige los repositorios")
        void constructorSinRelojExigeLosRepositorios() {
            assertThrows(NullPointerException.class,
                    () -> new ServicioCitasImpl(null, new CitaRepositorioEnMemoria()));
            assertThrows(NullPointerException.class,
                    () -> new ServicioCitasImpl(new SolicitudRepositorioEnMemoria(), null));
        }
    }

    // ------------------------------------------------------------------ SA · PF-3 en detalle

    @Nested
    @DisplayName("SA · Posible fallo PF-3 (todo o nada)")
    class TodoONada {

        @Test
        @DisplayName("SA-EU-24: si falla guardar la cita, la solicitud vuelve a estar pendiente")
        void siFallaGuardarLaCitaLaSolicitudVuelveAPendiente() {
            Escenario escenario = new Escenario("E1", "O1", "R2", FECHAS.get("F1"));

            assertThrows(IllegalStateException.class, () -> escenario.servicio.asignarCita(
                    new DatosAsignacionCita("SOL-001", FECHAS.get("F1"), "SALA-RX-1")));

            assertEquals(EstadoSolicitud.PENDIENTE,
                    escenario.solicitudes.buscarPorId("SOL-001").orElseThrow().estado());
            assertEquals(List.of("SOL-002", "SOL-001"), escenario.servicio.listarSolicitudesPendientes().stream()
                    .map(SolicitudPrueba::id).toList(), "La solicitud se puede volver a citar");
        }
    }

    // ------------------------------------------------------------------ intérprete de los casos

    /** Ejecuta un caso escrito con los códigos del apartado 4.1 y comprueba resultado y postcondición. */
    static void comprobar(String id, String entradas, String esperado) {
        Map<Character, String> v = new HashMap<>();
        for (String codigo : entradas.trim().split("\\s+")) {
            v.put(codigo.charAt(0), codigo);
        }
        LocalDateTime fecha = FECHAS.get(v.get('F'));
        Escenario escenario = new Escenario(v.get('E'), v.get('O'), v.get('R'), fecha);
        DatosAsignacionCita datos = new DatosAsignacionCita(TEXTOS.get(v.get('I')), fecha, TEXTOS.get(v.get('S')));

        if (esperado.equals("OK")) {
            Cita cita = escenario.servicio.asignarCita(datos);
            Cita esperada = new Cita("CITA-SOL-001", "SOL-001", "12345678Z", "Radiografía", fecha,
                    TEXTOS.get(v.get('S')).trim(), EstadoCita.ASIGNADA);
            assertEquals(esperada, cita, id);
            // PC1: la cita queda guardada y la solicitud, citada; la otra solicitud no cambia.
            assertEquals(Optional.of(esperada), escenario.citas.buscarPorSolicitud("SOL-001"), id);
            assertEquals(EstadoSolicitud.CITADA, escenario.solicitudes.buscarPorId("SOL-001").orElseThrow().estado(), id);
            assertEquals(EstadoSolicitud.PENDIENTE, escenario.solicitudes.buscarPorId("SOL-002").orElseThrow().estado(), id);
            return;
        }
        RuntimeException excepcion = assertThrows(RuntimeException.class, () -> escenario.servicio.asignarCita(datos), id);
        if (esperado.startsWith("DI(")) {
            assertEquals(DatosAsignacionInvalidosException.class, excepcion.getClass(), id);
            List<String> campos = Arrays.asList(esperado.substring(3, esperado.length() - 1).split(",\\s*"));
            assertTrue(campos.stream().anyMatch(campo -> excepcion.getMessage().contains(campo)),
                    id + ": el mensaje «" + excepcion.getMessage() + "» debe nombrar alguno de " + campos);
        } else {
            Class<?> clase = switch (esperado) {
                case "NOENC" -> SolicitudNoEncontradaException.class;
                case "NOPEND" -> SolicitudNoPendienteException.class;
                case "HUECO" -> HuecoOcupadoException.class;
                case "ISE" -> IllegalStateException.class;
                default -> throw new IllegalArgumentException("Resultado desconocido: " + esperado);
            };
            assertEquals(clase, excepcion.getClass(), id + ": " + excepcion.getMessage());
        }
        // PC2: no se guarda nada.
        escenario.comprobarQueNoCambiaNada();
    }

    /** Precondiciones: reloj en H, SOL-001 en el estado E, SOL-002 pendiente, citas según O y fallos según R. */
    static final class Escenario {
        final SolicitudRepositorioEnMemoria solicitudes;
        final CitaRepositorioEnMemoria citas;
        final ServicioCitasImpl servicio;
        private final EstadoSolicitud estadoInicial;
        private final Optional<Cita> citaExistente;
        /** Los fallos de R solo se activan cuando el escenario ya está preparado. */
        private final boolean[] fallar = new boolean[1];

        Escenario(String e, String o, String r, LocalDateTime fechaDelCaso) {
            solicitudes = new SolicitudRepositorioEnMemoria() {
                @Override
                public Optional<SolicitudPrueba> buscarPorId(String id) {
                    if (fallar[0] && r.equals("R5")) {
                        throw new IllegalStateException("R5");
                    }
                    return super.buscarPorId(id);
                }

                @Override
                public void guardar(SolicitudPrueba solicitud) {
                    // R3: falla al marcar la solicitud como citada; deshacer el cambio sí funciona.
                    if (fallar[0] && r.equals("R3") && solicitud.estado() == EstadoSolicitud.CITADA) {
                        throw new IllegalStateException("R3");
                    }
                    super.guardar(solicitud);
                }
            };
            citas = new CitaRepositorioEnMemoria() {
                @Override
                public void guardar(Cita cita) {
                    if (fallar[0] && r.equals("R2")) {
                        throw new IllegalStateException("R2");
                    }
                    super.guardar(cita);
                }

                @Override
                public boolean existeCitaEn(String sala, LocalDateTime fechaHora) {
                    if (fallar[0] && r.equals("R4")) {
                        throw new IllegalStateException("R4");
                    }
                    return super.existeCitaEn(sala, fechaHora);
                }
            };
            estadoInicial = e.equals("E2") ? EstadoSolicitud.CITADA : EstadoSolicitud.PENDIENTE;
            solicitudes.guardar(new SolicitudPrueba("SOL-001", "12345678Z", "Radiografía",
                    PrioridadSolicitud.ORDINARIO, estadoInicial));
            solicitudes.guardar(solicitud("SOL-002", PrioridadSolicitud.URGENTE, EstadoSolicitud.PENDIENTE));
            LocalDateTime fecha = fechaDelCaso == null ? FECHAS.get("F1") : fechaDelCaso;
            Cita otra = switch (o) {
                case "O1" -> null;
                case "O2" -> citaDeOtraSolicitud("SALA-RX-1", fecha);
                case "O3" -> citaDeOtraSolicitud("SALA-RX-1", fecha.plusMinutes(1));
                case "O4" -> citaDeOtraSolicitud("SALA-RX-2", fecha);
                default -> throw new IllegalArgumentException("O desconocido: " + o);
            };
            if (otra != null) {
                citas.guardar(otra);
            }
            citaExistente = Optional.ofNullable(otra);
            fallar[0] = true;
            servicio = new ServicioCitasImpl(solicitudes, citas, reloj());
        }

        void comprobarQueNoCambiaNada() {
            fallar[0] = false;
            assertEquals(estadoInicial, solicitudes.buscarPorId("SOL-001").orElseThrow().estado());
            assertEquals(EstadoSolicitud.PENDIENTE, solicitudes.buscarPorId("SOL-002").orElseThrow().estado());
            assertTrue(citas.buscarPorSolicitud("SOL-001").isEmpty(), "No debe guardarse ninguna cita");
            citaExistente.ifPresent(c -> assertEquals(Optional.of(c), citas.buscarPorSolicitud("SOL-900")));
        }
    }

    private static Cita citaDeOtraSolicitud(String sala, LocalDateTime fecha) {
        return new Cita("CITA-SOL-900", "SOL-900", "87654321X", "TAC", fecha, sala, EstadoCita.ASIGNADA);
    }

    private static SolicitudPrueba solicitud(String id, PrioridadSolicitud prioridad, EstadoSolicitud estado) {
        return new SolicitudPrueba(id, "01234567L", "TAC", prioridad, estado);
    }

    static Clock reloj() {
        return Clock.fixed(H.atZone(ZONA).toInstant(), ZONA);
    }
}
