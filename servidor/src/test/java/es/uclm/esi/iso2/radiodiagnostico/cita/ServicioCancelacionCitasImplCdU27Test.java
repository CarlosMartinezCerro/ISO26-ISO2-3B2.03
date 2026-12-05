package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudPrueba;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudRepositorioEnMemoria;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas del servicio del CdU27 diseñadas en {@code docs/testing/CdU27-diseno-pruebas.md}
 * (unidades SN y SC): each use, pairwise, decisiones, MC/DC y posibles fallos.
 *
 * <p>Los casos de SN y sus resultados esperados se leen de {@code /cdu27/sn-eachuse.csv} y
 * {@code /cdu27/sn-pairwise.csv}, generados con el oráculo a partir de las tablas 6.1 y 7.1
 * del diseño. Todos los DNI son ficticios.
 */
@DisplayName("CdU27 · Servicio de cancelación de citas (diseño de pruebas)")
class ServicioCancelacionCitasImplCdU27Test {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDateTime AHORA = LocalDateTime.of(2027, 3, 15, 10, 0);
    private static final String ID_CITA = "CITA-SOL-001";
    private static final String ID_SOLICITUD = "SOL-001";
    private static final String PACIENTE = "12345678Z";
    private static final String MOTIVO = "Avería del equipo";

    @Nested
    @DisplayName("SN · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0} · {1} {2} {3} {4} {5} {6} → {7}")
        @CsvFileSource(resources = "/cdu27/sn-eachuse.csv", numLinesToSkip = 1, encoding = "UTF-8")
        @DisplayName("SN · each use (apartado 6.1)")
        void eachUse(String id, String codigo, String motivo, String estado, String fecha,
                     String solicitud, String registro, String resultado, String estadoCita,
                     String estadoSolicitud, int cancelaciones, String motivoGuardado) {
            new Caso(codigo, motivo, estado, fecha, solicitud, registro)
                    .comprobar(id, resultado, estadoCita, estadoSolicitud, cancelaciones, motivoGuardado);
        }
    }

    @Nested
    @DisplayName("SN · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0} · {1} {2} {3} {4} {5} {6} → {7}")
        @CsvFileSource(resources = "/cdu27/sn-pairwise.csv", numLinesToSkip = 1, encoding = "UTF-8")
        @DisplayName("SN · pairwise (apartado 7.1, comprobado con PICT)")
        void pairwise(String id, String codigo, String motivo, String estado, String fecha,
                      String solicitud, String registro, String resultado, String estadoCita,
                      String estadoSolicitud, int cancelaciones, String motivoGuardado) {
            new Caso(codigo, motivo, estado, fecha, solicitud, registro)
                    .comprobar(id, resultado, estadoCita, estadoSolicitud, cancelaciones, motivoGuardado);
        }
    }

    @Nested
    @DisplayName("SN · Decisiones y MC/DC")
    class Decisiones {

        @ParameterizedTest(name = "{0} · código {1}, motivo {2} → {3}")
        @CsvSource({
                // d1 = A || B en el código (A: es null; B: está en blanco)
                "SN-MC-01, I3, M1, DATOS",          // A=V          -> V
                "SN-MC-02, I5, M1, DATOS",          // A=F, B=V     -> V
                "SN-MC-03, I1, M1, OK",             // A=F, B=F     -> F
                // d2 = A || B en el motivo
                "SN-MC-04, I1, M3, DATOS",          // A=V          -> V
                "SN-MC-05, I1, M5, DATOS",          // A=F, B=V     -> V
                // d3 = longitud > 200
                "SN-DC-01, I1, M7, OK",             // 200 -> F
                "SN-DC-02, I1, M8, DATOS",          // 201 -> V
        })
        @DisplayName("SN · MC/DC de d1 y d2, decisión d3 (apartados 8 y 9)")
        void datos(String id, String codigo, String motivo, String resultado) {
            Caso caso = new Caso(codigo, motivo, "E1", "T4", "S1", "G1");
            caso.comprobar(id, resultado,
                    resultado.equals("OK") ? "CANCELADA" : "ASIGNADA",
                    resultado.equals("OK") ? "CANCELADA" : "CITADA",
                    resultado.equals("OK") ? 1 : 0,
                    resultado.equals("OK") ? (motivo.equals("M7") ? "MX200" : "MA") : "-");
        }

        @ParameterizedTest(name = "{0} · {1} {2} → {3}")
        @CsvSource({
                "SN-DC-03, E1, T4, OK",             // d4 estado == CANCELADA: F
                "SN-DC-04, E3, T4, NO_CANCELABLE",  // d4: V
                "SN-DC-05, E1, T1, NO_CANCELABLE",  // d5 fecha anterior a ahora: V
                "SN-DC-06, E1, T2, OK",             // d5: F en el límite (la cita es ahora)
                "SN-DC-07, E4, T4, NO_CANCELABLE",  // d4b estado no es ASIGNADA ni CONFIRMADA (CdU20): V
        })
        @DisplayName("SN · decisiones d4, d4b y d5 (apartado 8)")
        void estadoYFecha(String id, String estado, String fecha, String resultado) {
            boolean ok = resultado.equals("OK");
            new Caso("I1", "M1", estado, fecha, "S1", "G1").comprobar(id, resultado,
                    ok ? "CANCELADA" : Caso.estado(estado).name(),
                    ok ? "CANCELADA" : "CITADA", ok ? 1 : 0, ok ? "MA" : "-");
        }
    }

    @Nested
    @DisplayName("SC · Each use (constructores)")
    class Constructores {

        @ParameterizedTest(name = "{0} · repositorio nulo: {1}")
        @CsvSource({"SC-EU-01, citas", "SC-EU-02, solicitudes", "SC-EU-03, cancelaciones", "SC-EU-04, reloj"})
        @DisplayName("SC · cada dependencia nula se rechaza")
        void dependenciaNula(String id, String nula) {
            CitaRepositorio citas = nula.equals("citas") ? null : new CitaRepositorioEnMemoria();
            SolicitudRepositorioEnMemoria solicitudes =
                    nula.equals("solicitudes") ? null : new SolicitudRepositorioEnMemoria();
            CancelacionRepositorio cancelaciones =
                    nula.equals("cancelaciones") ? null : new CancelacionRepositorioEnMemoria();
            Clock reloj = nula.equals("reloj") ? null : Clock.systemDefaultZone();
            assertThrows(NullPointerException.class,
                    () -> new ServicioCancelacionCitasImpl(citas, solicitudes, cancelaciones, reloj), id);
        }

        @Test
        @DisplayName("SC-EU-05 · el constructor sin reloj usa el del sistema")
        void constructorSinReloj() {
            CitaRepositorioEnMemoria citas = new CitaRepositorioEnMemoria();
            citas.guardar(new Cita(ID_CITA, ID_SOLICITUD, PACIENTE, "TAC",
                    LocalDateTime.now().plusDays(1), "SALA-RX-1", EstadoCita.ASIGNADA));
            new ServicioCancelacionCitasImpl(citas, new SolicitudRepositorioEnMemoria(),
                    new CancelacionRepositorioEnMemoria()).cancelarCita(ID_CITA, MOTIVO);
            assertEquals(EstadoCita.CANCELADA, citas.buscarPorId(ID_CITA).orElseThrow().estado());
        }
    }

    @Nested
    @DisplayName("SN · Posibles fallos")
    class PosiblesFallos {

        @Test
        @Disabled("PX-1: pendiente de decisión del equipo")
        @DisplayName("SN-PF-01 · 200 emojis caben en el límite de 200 caracteres del motivo")
        void motivoConEmojis() {
            // "🩻" ocupa dos unidades UTF-16: 200 emojis son 400 para String.length().
            // MySQL (utf8mb4) cuenta 200 caracteres. ¿El límite es de caracteres o de unidades?
            Caso caso = new Caso("I1", "M1", "E1", "T4", "S1", "G1");
            caso.servicio.cancelarCita(ID_CITA, "🩻".repeat(200));
            assertEquals(EstadoCita.CANCELADA, caso.citas.buscarPorId(ID_CITA).orElseThrow().estado());
        }
    }

    /** Prepara los repositorios de un caso a partir de sus códigos (apartado 4.1). */
    private static final class Caso {

        final CitaRepositorioEnMemoria citas = new CitaRepositorioEnMemoria();
        final SolicitudesQueFallan solicitudes = new SolicitudesQueFallan();
        final CancelacionesQueFallan cancelaciones = new CancelacionesQueFallan();
        final ServicioCancelacionCitasImpl servicio;
        final String codigo;
        final String motivo;

        Caso(String codigo, String motivo, String estado, String fecha, String solicitud, String registro) {
            this.codigo = codigo(codigo);
            this.motivo = motivo(motivo);
            citas.guardar(new Cita(ID_CITA, ID_SOLICITUD, PACIENTE, "Radiografía", fecha(fecha),
                    "SALA-RX-1", estado(estado)));
            if (!solicitud.equals("S2")) {
                solicitudes.guardar(new SolicitudPrueba(ID_SOLICITUD, PACIENTE, "Radiografía",
                        PrioridadSolicitud.ORDINARIO, EstadoSolicitud.CITADA));
            }
            solicitudes.fallar = solicitud.equals("S3");
            cancelaciones.fallar = registro.equals("G2");
            servicio = new ServicioCancelacionCitasImpl(citas, solicitudes, cancelaciones,
                    Clock.fixed(AHORA.atZone(ZONA).toInstant(), ZONA));
        }

        void comprobar(String id, String resultado, String estadoCita, String estadoSolicitud,
                       int numCancelaciones, String motivoGuardado) {
            switch (resultado) {
                case "OK" -> {
                    Cancelacion cancelacion = servicio.cancelarCita(codigo, motivo);
                    assertEquals(valorMotivo(motivoGuardado), cancelacion.motivo(), id);
                    assertEquals(AHORA, cancelacion.fechaCancelacion(), id);
                }
                case "DATOS" -> assertThrows(DatosCancelacionInvalidosException.class,
                        () -> servicio.cancelarCita(codigo, motivo), id);
                case "NO_ENCONTRADA" -> assertThrows(CitaNoEncontradaException.class,
                        () -> servicio.cancelarCita(codigo, motivo), id);
                case "NO_CANCELABLE" -> assertThrows(CitaNoCancelableException.class,
                        () -> servicio.cancelarCita(codigo, motivo), id);
                case "ISE" -> assertThrows(IllegalStateException.class,
                        () -> servicio.cancelarCita(codigo, motivo), id);
                default -> fail(id + ": resultado esperado desconocido " + resultado);
            }
            assertEquals(estadoCita, citas.buscarPorId(ID_CITA).orElseThrow().estado().name(),
                    id + ": estado de la cita");
            assertEquals(estadoSolicitud, solicitudes.buscarPorId(ID_SOLICITUD)
                    .map(s -> s.estado().name()).orElse("-"), id + ": estado de la solicitud");
            assertEquals(numCancelaciones, cancelaciones.buscarTodas().size(), id + ": cancelaciones");
        }

        private static String codigo(String c) {
            return switch (c) {
                case "I1" -> ID_CITA;
                case "I2" -> " " + ID_CITA + " ";
                case "I3" -> null;
                case "I4" -> "";
                case "I5" -> " ";
                case "I6" -> "CITA-SOL-999";
                case "I7" -> "cita-sol-001";
                default -> throw new IllegalArgumentException(c);
            };
        }

        private static String motivo(String m) {
            return switch (m) {
                case "M1" -> MOTIVO;
                case "M2" -> " " + MOTIVO + " ";
                case "M3" -> null;
                case "M4" -> "";
                case "M5" -> "\t";
                case "M6" -> "x";
                case "M7" -> "x".repeat(200);
                case "M8" -> "x".repeat(201);
                case "M9" -> " " + "x".repeat(200) + " ";
                default -> throw new IllegalArgumentException(m);
            };
        }

        private static String valorMotivo(String guardado) {
            return switch (guardado) {
                case "MA" -> MOTIVO;
                case "MX1" -> "x";
                case "MX200" -> "x".repeat(200);
                default -> throw new IllegalArgumentException(guardado);
            };
        }

        private static EstadoCita estado(String e) {
            return switch (e) {
                case "E1" -> EstadoCita.ASIGNADA;
                case "E2" -> EstadoCita.CONFIRMADA;
                case "E3" -> EstadoCita.CANCELADA;
                case "E4" -> EstadoCita.REALIZADA;
                default -> throw new IllegalArgumentException(e);
            };
        }

        private static LocalDateTime fecha(String t) {
            return switch (t) {
                case "T1" -> AHORA.minusMinutes(1);
                case "T2" -> AHORA;
                case "T3" -> AHORA.plusMinutes(1);
                case "T4" -> AHORA.plusDays(30);
                default -> throw new IllegalArgumentException(t);
            };
        }
    }

    /** Solicitudes en memoria que, si se indica, fallan al guardar (S3). */
    private static final class SolicitudesQueFallan extends SolicitudRepositorioEnMemoria {
        boolean fallar;

        @Override
        public void guardar(SolicitudPrueba solicitud) {
            if (fallar) {
                throw new IllegalStateException("No se pudo guardar la solicitud.");
            }
            super.guardar(solicitud);
        }
    }

    /** Registro de cancelaciones que, si se indica, falla al guardar (G2). */
    private static final class CancelacionesQueFallan implements CancelacionRepositorio {
        final List<Cancelacion> guardadas = new ArrayList<>();
        boolean fallar;

        @Override
        public void guardar(Cancelacion cancelacion) {
            if (fallar) {
                throw new IllegalStateException("No se pudo guardar la cancelación.");
            }
            guardadas.add(cancelacion);
        }

        @Override
        public List<Cancelacion> buscarTodas() {
            return List.copyOf(guardadas);
        }
    }
}
