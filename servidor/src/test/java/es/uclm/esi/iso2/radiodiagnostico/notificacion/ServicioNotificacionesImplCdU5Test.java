package es.uclm.esi.iso2.radiodiagnostico.notificacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import es.uclm.esi.iso2.radiodiagnostico.paciente.Paciente;
import es.uclm.esi.iso2.radiodiagnostico.paciente.PacienteRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.paciente.PacienteRepositorioEnMemoria;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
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
 * CdU5, unidades SN ({@code notificar}, método crítico), SH ({@code historialPaciente}) y SC (constructores)
 * de {@link ServicioNotificacionesImpl}. Diseño: docs/testing/CdU5-diseno-pruebas.md.
 */
@DisplayName("CdU5 · ServicioNotificacionesImpl")
class ServicioNotificacionesImplCdU5Test {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 2, 10, 30);
    private static final Map<String, String> VALORES = new HashMap<>();

    static {
        VALORES.put("D1", "12345678Z");
        VALORES.put("D2", "87654321X");
        VALORES.put("D3", "01234567L");
        VALORES.put("D4", "99999999R");
        VALORES.put("D5", null);
        VALORES.put("D6", "");
        VALORES.put("D7", " ");
        VALORES.put("D8", " 12345678z ");
        VALORES.put("A1", "Recordatorio de cita");
        VALORES.put("A2", "x".repeat(1));
        VALORES.put("A3", "x".repeat(99));
        VALORES.put("A4", "x".repeat(100));
        VALORES.put("A5", "x".repeat(101));
        VALORES.put("A6", null);
        VALORES.put("A7", "");
        VALORES.put("A8", " ");
        VALORES.put("A9", " " + "x".repeat(100) + " ");
        VALORES.put("M1", "Traiga la tarjeta sanitaria.");
        VALORES.put("M2", "x".repeat(1));
        VALORES.put("M3", "x".repeat(499));
        VALORES.put("M4", "x".repeat(500));
        VALORES.put("M5", "x".repeat(501));
        VALORES.put("M6", null);
        VALORES.put("M7", "");
        VALORES.put("M8", " ");
    }

    // ------------------------------------------------------------------ SN · each use

    @Nested
    @DisplayName("SN · Each use")
    class NotificarEachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SN-EU-01 a SN-EU-05: valores válidos combinados")
        @CsvSource(delimiter = '|', value = {
                "SN-EU-01 = SN-DC-01 = SN-MC-03 | D1 C1 A1 M1 T1 R1 N1 P1 | OK(NOT-001,600111222)",
                "SN-EU-02 | D2 C2 A2 M2 T2 R1 N2 P1 | OK(NOT-010,87654321X)",
                "SN-EU-03 | D3 C2 A3 M3 T3 R1 N3 P1 | OK(NOT-1000,01234567L)",
                "SN-EU-04 | D8 C1 A4 M4 T1 R1 N1 P1 | OK(NOT-001,600111222)",
                "SN-EU-05 = SN-DC-02 | D1 C2 A9 M1 T1 R1 N1 P1 | OK(NOT-001,12345678Z)"})
        void valoresValidos(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SN-EU-06 a SN-EU-25: un solo valor inválido")
        @CsvSource(delimiter = '|', value = {
                "SN-EU-06 = SN-DC-08 | D4 C1 A1 M1 T1 R1 N1 P1 | PNE",
                "SN-EU-07 = SN-MC-01 | D5 C1 A1 M1 T1 R1 N1 P1 | NI(dni)",
                "SN-EU-08 | D6 C1 A1 M1 T1 R1 N1 P1 | NI(dni)",
                "SN-EU-09 = SN-MC-02 | D7 C1 A1 M1 T1 R1 N1 P1 | NI(dni)",
                "SN-EU-10 = SN-DC-03 | D1 C3 A1 M1 T1 R1 N1 P1 | NI(canal)",
                "SN-EU-11 = SN-DC-05 | D1 C1 A5 M1 T1 R1 N1 P1 | NI(asunto,largo)",
                "SN-EU-12 = SN-MC-04 | D1 C1 A6 M1 T1 R1 N1 P1 | NI(asunto)",
                "SN-EU-13 | D1 C1 A7 M1 T1 R1 N1 P1 | NI(asunto)",
                "SN-EU-14 = SN-MC-05 | D1 C1 A8 M1 T1 R1 N1 P1 | NI(asunto)",
                "SN-EU-15 = SN-DC-07 | D1 C1 A1 M5 T1 R1 N1 P1 | NI(mensaje,largo)",
                "SN-EU-16 = SN-DC-06 | D1 C1 A1 M6 T1 R1 N1 P1 | NI(mensaje)",
                "SN-EU-17 | D1 C1 A1 M7 T1 R1 N1 P1 | NI(mensaje)",
                "SN-EU-18 | D1 C1 A1 M8 T1 R1 N1 P1 | NI(mensaje)",
                "SN-EU-19 | D1 C1 A1 M1 T4 R1 N1 P1 | NPE",
                "SN-EU-20 | D1 C1 A1 M1 T1 R2 N1 P1 | ISE",
                "SN-EU-21 | D1 C1 A1 M1 T1 R3 N1 P1 | ISE",
                "SN-EU-22 | D1 C1 A1 M1 T1 R4 N1 P1 | ISE",
                "SN-EU-23 | D1 C1 A1 M1 T1 R1 N1 P2 | PND",
                "SN-EU-24 = SN-MC-07 | D2 C1 A1 M1 T1 R1 N1 P1 | NI(teléfono)",
                "SN-EU-25 = SN-MC-08 | D3 C1 A1 M1 T1 R1 N1 P1 | NI(teléfono)"})
        void unValorInvalido(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @Test
        @DisplayName("SN-EU-26 = SN-DC-04: datos null")
        void datosNulos() {
            Escenario escenario = new Escenario("R1", "N1", "P1");
            NotificacionInvalidaException error = assertThrows(NotificacionInvalidaException.class,
                    () -> escenario.servicio.notificar(null, TipoNotificacion.GENERAL));
            assertEquals("Los datos de la notificación son obligatorios.", error.getMessage());
            escenario.comprobarNada("SN-EU-26");
        }

        @Disabled("PF-1: pendiente de decisión del equipo, ver apartado 11")
        @Test
        @DisplayName("SN-PF-01 · Posible fallo PF-1: si no se puede guardar, no se envía")
        void posibleFalloPf1() {
            Escenario escenario = new Escenario("R2", "N1", "P1");
            assertThrows(IllegalStateException.class, () -> escenario.servicio.notificar(
                    new DatosNotificacion("12345678Z", CanalNotificacion.SMS, "Asunto", "Mensaje"),
                    TipoNotificacion.GENERAL));
            assertEquals(0, escenario.pasarela.enviadas.size(), "No debe enviarse lo que no queda en el historial");
        }
    }

    // ------------------------------------------------------------------ SN · pairwise

    @Nested
    @DisplayName("SN · Pairwise")
    class NotificarPairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SN-PW-01 a SN-PW-72")
        @CsvFileSource(resources = "/cdu5/sn-pairwise.csv", delimiter = '|')
        void pairwise(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }
    }

    // ------------------------------------------------------------------ SH

    @Nested
    @DisplayName("SH · Pairwise (= producto cartesiano): historial")
    class Historial {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SH-PW-01 a SH-PW-12")
        @CsvSource(delimiter = '|', value = {
                "SH-PW-01 = SH-DC-02 | D1 R1 | NOT-003 NOT-001",
                "SH-PW-02 | D1 R5 | ISE",
                "SH-PW-03 | D4 R1 | ''",
                "SH-PW-04 | D4 R5 | ISE",
                "SH-PW-05 = SH-MC-01 = SH-DC-01 | D5 R1 | NI(dni)",
                "SH-PW-06 | D5 R5 | NI(dni)",
                "SH-PW-07 | D6 R1 | NI(dni)",
                "SH-PW-08 | D6 R5 | NI(dni)",
                "SH-PW-09 = SH-MC-02 | D7 R1 | NI(dni)",
                "SH-PW-10 | D7 R5 | NI(dni)",
                "SH-PW-11 = SH-MC-03 | D8 R1 | NOT-003 NOT-001",
                "SH-PW-12 | D8 R5 | ISE"})
        void historial(String id, String entradas, String esperado) {
            String[] e = entradas.split(" ");
            Escenario escenario = new Escenario(e[1], "N1", "P1");
            Notificacion n1 = notificacion("NOT-001", "12345678Z", AHORA.minusDays(3));
            Notificacion n2 = notificacion("NOT-002", "87654321X", AHORA.minusDays(2));
            Notificacion n3 = notificacion("NOT-003", "12345678Z", AHORA.minusDays(1));
            escenario.precargar(n1, n2, n3);
            String dni = VALORES.get(e[0]);

            if (esperado.startsWith("NI(") || esperado.equals("ISE")) {
                excepcion(id, esperado, () -> escenario.servicio.historialPaciente(dni));
            } else {
                List<String> ids = escenario.servicio.historialPaciente(dni).stream().map(Notificacion::id).toList();
                assertEquals(esperado.isBlank() ? List.of() : List.of(esperado.split(" ")), ids, id);
            }
            assertEquals(3, escenario.notificaciones.sinFallos(), id + ": no cambia nada");
        }
    }

    // ------------------------------------------------------------------ SC

    @Nested
    @DisplayName("SC · Each use: constructores")
    class Constructores {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SC-EU-01 a SC-EU-05")
        @CsvSource(delimiter = '|', value = {
                "SC-EU-01 | N V V V | pacientes",
                "SC-EU-02 | V N V V | notificaciones",
                "SC-EU-03 | V V N V | pasarela",
                "SC-EU-04 | V V V N | reloj",
                "SC-EU-05 | V V V V | OK"})
        void constructores(String id, String entradas, String esperado) {
            String[] e = entradas.split(" ");
            PacienteRepositorio pacientes = e[0].equals("V") ? new PacienteRepositorioEnMemoria() : null;
            NotificacionRepositorio notificaciones = e[1].equals("V") ? new NotificacionRepositorioEnMemoria() : null;
            PasarelaNotificaciones pasarela = e[2].equals("V") ? new PasarelaNotificacionesSimulada() : null;
            Clock reloj = e[3].equals("V") ? Clock.systemDefaultZone() : null;
            if (esperado.equals("OK")) {
                new ServicioNotificacionesImpl(pacientes, notificaciones, pasarela, reloj);
                new ServicioNotificacionesImpl(pacientes, notificaciones, pasarela);
            } else {
                NullPointerException error = assertThrows(NullPointerException.class,
                        () -> new ServicioNotificacionesImpl(pacientes, notificaciones, pasarela, reloj), id);
                assertTrue(error.getMessage().contains(esperado), id + ": el mensaje nombra la dependencia");
            }
        }
    }

    // ------------------------------------------------------------------ intérprete

    /** Entradas en el orden D C A M T R N P (apartado 4.1). */
    private static void comprobar(String id, String entradas, String esperado) {
        String[] e = entradas.split(" ");
        Escenario escenario = new Escenario(e[5], e[6], e[7]);
        CanalNotificacion canal = switch (e[1]) {
            case "C1" -> CanalNotificacion.SMS;
            case "C2" -> CanalNotificacion.APLICACION;
            default -> null;
        };
        TipoNotificacion tipo = switch (e[4]) {
            case "T1" -> TipoNotificacion.GENERAL;
            case "T2" -> TipoNotificacion.CITA;
            case "T3" -> TipoNotificacion.INFORME;
            default -> null;
        };
        DatosNotificacion datos = new DatosNotificacion(VALORES.get(e[0]), canal, VALORES.get(e[2]), VALORES.get(e[3]));

        if (esperado.startsWith("OK(")) {
            String[] partes = esperado.substring(3, esperado.length() - 1).split(",");
            Notificacion n = escenario.servicio.notificar(datos, tipo);
            String dni = datos.dniPaciente().trim().toUpperCase();
            assertEquals(new Notificacion(partes[0], dni, tipo, canal, partes[1], datos.asunto().trim(),
                    datos.mensaje().trim(), AHORA), n, id);
            // Postcondición: se entrega una vez y se guarda.
            assertEquals(List.of(n), escenario.pasarela.enviadas, id + ": se entrega");
            assertSame(n, escenario.notificaciones.guardadas.get(escenario.notificaciones.guardadas.size() - 1),
                    id + ": se guarda");
            assertEquals(escenario.previas + 1, escenario.notificaciones.sinFallos(), id + ": una más");
        } else {
            excepcion(id, esperado, () -> escenario.servicio.notificar(datos, tipo));
            assertEquals(escenario.previas, escenario.notificaciones.sinFallos(), id + ": no se guarda");
            int enviadas = escenario.pasarela.enviadas.size();
            if (esperado.equals("PND") || (esperado.equals("ISE") && e[5].equals("R2"))) {
                assertEquals(1, enviadas, id + ": se intentó entregar");
            } else {
                assertEquals(0, enviadas, id + ": no se intenta entregar");
            }
        }
    }

    private static void excepcion(String id, String esperado, Runnable accion) {
        switch (esperado.contains("(") ? esperado.substring(0, esperado.indexOf('(')) : esperado) {
            case "NI" -> {
                String detalle = esperado.substring(3, esperado.length() - 1);
                NotificacionInvalidaException error = assertThrows(NotificacionInvalidaException.class, accion::run, id);
                String[] partes = detalle.split(",");
                if (partes[0].equals("teléfono")) {
                    assertTrue(error.getMessage().contains("no tiene teléfono"), id + ": " + error.getMessage());
                } else if (partes.length > 1) {
                    assertEquals("El campo " + partes[0] + " no puede tener más de "
                            + (partes[0].equals("asunto") ? 100 : 500) + " caracteres.", error.getMessage(), id);
                } else {
                    assertEquals("El campo " + partes[0] + " es obligatorio.", error.getMessage(), id);
                }
            }
            case "PNE" -> {
                PacienteNoEncontradoException error = assertThrows(PacienteNoEncontradoException.class, accion::run, id);
                assertEquals("No existe ningún paciente con el DNI 99999999R.", error.getMessage(), id);
            }
            case "PND" -> assertThrows(PasarelaNoDisponibleException.class, accion::run, id);
            case "ISE" -> assertThrows(IllegalStateException.class, accion::run, id);
            case "NPE" -> assertThrows(NullPointerException.class, accion::run, id);
            default -> fail(id + ": resultado desconocido " + esperado);
        }
    }

    private static Notificacion notificacion(String id, String dni, LocalDateTime fecha) {
        return new Notificacion(id, dni, TipoNotificacion.GENERAL, CanalNotificacion.APLICACION, dni, "Asunto",
                "Mensaje", fecha);
    }

    /**
     * Pacientes: 12345678Z (teléfono 600111222), 87654321X (sin teléfono) y 01234567L (teléfono en blanco).
     * R: R1 todo funciona; R2 falla guardar la notificación; R3 falla buscar el paciente; R4 falla contar;
     * R5 falla buscar el historial. N: notificaciones previas (0, 9 o 999). P: P1 pasarela funciona; P2 no.
     */
    private static final class Escenario {
        final RepositorioNotificacionesFalso notificaciones;
        final PasarelaEspia pasarela;
        final ServicioNotificacionesImpl servicio;
        final int previas;

        Escenario(String r, String n, String p) {
            PacienteRepositorioEnMemoria memoria = new PacienteRepositorioEnMemoria();
            memoria.guardar(new Paciente("12345678Z", "Lucía", "Pérez Gómez", LocalDate.of(1990, 5, 3), "600111222"));
            memoria.guardar(new Paciente("87654321X", "Mario", "Ruiz López", LocalDate.of(1985, 1, 20), null));
            memoria.guardar(new Paciente("01234567L", "Ana", "Sanz Díaz", LocalDate.of(2000, 7, 9), " "));
            PacienteRepositorio pacientes = r.equals("R3") ? new PacienteRepositorio() {
                @Override
                public void guardar(Paciente paciente) {
                    memoria.guardar(paciente);
                }

                @Override
                public Optional<Paciente> buscarPorDni(String dni) {
                    throw new IllegalStateException("MySQL caído");
                }

                @Override
                public void actualizar(Paciente paciente) {
                    // CdU23 añadió actualizar a la interfaz; este test no lo usa.
                    throw new UnsupportedOperationException();
                }

                @Override
                public boolean eliminar(String dni) {
                    // CdU24 añadió eliminar a la interfaz; este test no lo usa.
                    throw new UnsupportedOperationException();
                }

                @Override
                public int contar() {
                    throw new UnsupportedOperationException();
                }
            } : memoria;
            notificaciones = new RepositorioNotificacionesFalso(r);
            previas = switch (n) {
                case "N1" -> 0;
                case "N2" -> 9;
                case "N3" -> 999;
                default -> throw new IllegalArgumentException(n);
            };
            for (int i = 1; i <= previas; i++) {
                notificaciones.precargar(notificacion(String.format("NOT-%03d", i), "01234567L", AHORA.minusDays(1)));
            }
            pasarela = new PasarelaEspia(p.equals("P2"));
            servicio = new ServicioNotificacionesImpl(pacientes, notificaciones, pasarela,
                    Clock.fixed(AHORA.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault()));
        }

        void precargar(Notificacion... lista) {
            for (Notificacion n : lista) {
                notificaciones.precargar(n);
            }
        }

        void comprobarNada(String id) {
            assertEquals(0, pasarela.enviadas.size(), id + ": no se entrega");
            assertEquals(previas, notificaciones.sinFallos(), id + ": no se guarda");
        }
    }

    /** Repositorio en memoria que, según R, falla al guardar, contar o buscar. */
    private static final class RepositorioNotificacionesFalso extends NotificacionRepositorioEnMemoria {
        private final String r;
        final List<Notificacion> guardadas = new ArrayList<>();
        private int total;

        RepositorioNotificacionesFalso(String r) {
            this.r = r;
        }

        void precargar(Notificacion n) {
            super.guardar(n);
            total++;
        }

        @Override
        public void guardar(Notificacion notificacion) {
            if (r.equals("R2")) {
                throw new IllegalStateException("No se pudo guardar la notificación.");
            }
            guardadas.add(notificacion);
            super.guardar(notificacion);
            total++;
        }

        @Override
        public int contar() {
            if (r.equals("R4")) {
                throw new IllegalStateException("No se pudieron contar las notificaciones.");
            }
            return super.contar();
        }

        @Override
        public List<Notificacion> buscarPorPaciente(String dniPaciente) {
            if (r.equals("R5")) {
                throw new IllegalStateException("No se pudieron buscar las notificaciones.");
            }
            return super.buscarPorPaciente(dniPaciente);
        }

        /** Cuántas hay guardadas de verdad, sin pasar por los fallos simulados. */
        int sinFallos() {
            assertEquals(total, super.contar());
            return total;
        }
    }

    /** Pasarela que guarda lo que entrega o, con P2, falla. */
    private static final class PasarelaEspia implements PasarelaNotificaciones {
        private final boolean falla;
        final List<Notificacion> enviadas = new ArrayList<>();

        PasarelaEspia(boolean falla) {
            this.falla = falla;
        }

        @Override
        public void enviar(Notificacion notificacion) {
            enviadas.add(notificacion);
            if (falla) {
                throw new PasarelaNoDisponibleException("Operador de SMS caído");
            }
        }
    }
}
