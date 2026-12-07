package es.uclm.esi.iso2.radiodiagnostico.encuesta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU9, unidades SE ({@code responder}, método crítico), SK (constructores) y EM ({@code Encuesta.media})
 * de {@link ServicioEncuestasImpl}. Citas y encuestas en memoria; el repositorio de encuestas puede fallar
 * al guardar. Diseño: docs/testing/CdU9-diseno-pruebas.md.
 */
@DisplayName("CdU9 · ServicioEncuestasImpl")
class ServicioEncuestasImplCdU9Test {

    static final String CITA = "CIT-001";
    static final String DNI = "12345678Z";
    static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 6, 10, 30);
    static final Clock RELOJ = Clock.fixed(AHORA.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
    private static final Map<String, Object> VALORES = new HashMap<>();

    static {
        VALORES.put("I1", CITA);
        VALORES.put("I2", " CIT-001 ");
        VALORES.put("I3", null);
        VALORES.put("I4", "");
        VALORES.put("I5", "  ");
        VALORES.put("D1", DNI);
        VALORES.put("D2", " 12345678z ");
        VALORES.put("D3", null);
        VALORES.put("D4", "");
        VALORES.put("D5", "87654321X");
        VALORES.put("V0", 0);
        VALORES.put("V1", 1);
        VALORES.put("V2", 2);
        VALORES.put("V4", 4);
        VALORES.put("V5", 5);
        VALORES.put("V6", 6);
        VALORES.put("VN", null);
        VALORES.put("C1", null);
        VALORES.put("C2", "");
        VALORES.put("C3", "   ");
        VALORES.put("C4", "Muy amables");
        VALORES.put("C5", "c".repeat(499));
        VALORES.put("C6", "c".repeat(500));
        VALORES.put("C7", "c".repeat(501));
        VALORES.put("C8", "  Muy amables  ");
        VALORES.put("C9", " " + "c".repeat(500) + " ");
    }

    /** Comentario que debe quedar guardado para cada C válido. */
    private static final Map<String, String> GUARDADO = new HashMap<>();

    static {
        GUARDADO.put("C1", null);
        GUARDADO.put("C2", null);
        GUARDADO.put("C3", null);
        GUARDADO.put("C4", "Muy amables");
        GUARDADO.put("C5", "c".repeat(499));
        GUARDADO.put("C6", "c".repeat(500));
        GUARDADO.put("C8", "Muy amables");
        GUARDADO.put("C9", "c".repeat(500));
    }

    // ------------------------------------------------------------------ SE · each use

    @Nested
    @DisplayName("SE · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SE-EU-01 a SE-EU-04: valores válidos combinados")
        @CsvSource(delimiter = '|', value = {
                "SE-EU-01 = SE-DC-01 = SE-MC-01 | I1 D1 V1 V5 V2 V4 C1 X1 Y1 R1 | OK(ENC-001) | guard=1",
                "SE-EU-02 | I2 D2 V5 V1 V4 V2 C4 X1 Y1 R1 | OK(ENC-001) | guard=1",
                "SE-EU-03 | I1 D2 V2 V4 V5 V1 C6 X1 Y1 R1 | OK(ENC-001) | guard=1",
                "SE-EU-04 | I2 D1 V4 V2 V1 V5 C8 X1 Y1 R1 | OK(ENC-001) | guard=1"})
        void validos(String id, String entradas, String esperado, String post) {
            comprobar(id, entradas, esperado, post);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SE-EU-05 a SE-EU-27: un solo valor inválido o un estado alternativo")
        @CsvSource(delimiter = '|', value = {
                "SE-EU-05 = SE-DC-03 | I3 D1 V1 V5 V2 V4 C1 X1 Y1 R1 | NI(cita) | guard=0",
                "SE-EU-06 | I4 D1 V1 V5 V2 V4 C1 X1 Y1 R1 | NI(cita) | guard=0",
                "SE-EU-07 | I5 D1 V1 V5 V2 V4 C1 X1 Y1 R1 | NI(cita) | guard=0",
                "SE-EU-08 = SE-DC-04 | I1 D3 V1 V5 V2 V4 C1 X1 Y1 R1 | NI(dni) | guard=0",
                "SE-EU-09 | I1 D4 V1 V5 V2 V4 C1 X1 Y1 R1 | NI(dni) | guard=0",
                "SE-EU-10 = SE-DC-08 | I1 D5 V1 V5 V2 V4 C1 X1 Y1 R1 | CNE | guard=0",
                "SE-EU-11 = SE-DC-05 | I1 D1 VN V5 V2 V4 C1 X1 Y1 R1 | NI(atencion-falta) | guard=0",
                "SE-EU-12 | I1 D1 V1 VN V2 V4 C1 X1 Y1 R1 | NI(puntualidad-falta) | guard=0",
                "SE-EU-13 | I1 D1 V1 V5 VN V4 C1 X1 Y1 R1 | NI(instalaciones-falta) | guard=0",
                "SE-EU-14 | I1 D1 V1 V5 V2 VN C1 X1 Y1 R1 | NI(informacion-falta) | guard=0",
                "SE-EU-15 = SE-DC-06 = SE-MC-02 | I1 D1 V0 V5 V2 V4 C1 X1 Y1 R1 | NI(atencion-rango) | guard=0",
                "SE-EU-16 = SE-MC-03 | I1 D1 V6 V5 V2 V4 C1 X1 Y1 R1 | NI(atencion-rango) | guard=0",
                "SE-EU-17 | I1 D1 V1 V0 V2 V4 C1 X1 Y1 R1 | NI(puntualidad-rango) | guard=0",
                "SE-EU-18 | I1 D1 V1 V6 V2 V4 C1 X1 Y1 R1 | NI(puntualidad-rango) | guard=0",
                "SE-EU-19 | I1 D1 V1 V5 V0 V4 C1 X1 Y1 R1 | NI(instalaciones-rango) | guard=0",
                "SE-EU-20 | I1 D1 V1 V5 V6 V4 C1 X1 Y1 R1 | NI(instalaciones-rango) | guard=0",
                "SE-EU-21 | I1 D1 V1 V5 V2 V0 C1 X1 Y1 R1 | NI(informacion-rango) | guard=0",
                "SE-EU-22 | I1 D1 V1 V5 V2 V6 C1 X1 Y1 R1 | NI(informacion-rango) | guard=0",
                "SE-EU-23 = SE-DC-07 | I1 D1 V1 V5 V2 V4 C7 X1 Y1 R1 | NI(comentario) | guard=0",
                "SE-EU-24 | I1 D1 V1 V5 V2 V4 C1 X2 Y1 R1 | CNE | guard=0",
                "SE-EU-25 = SE-DC-09 | I1 D1 V1 V5 V2 V4 C1 X3 Y1 R1 | END | guard=0",
                "SE-EU-26 = SE-DC-10 | I1 D1 V1 V5 V2 V4 C1 X1 Y2 R1 | EYR | guard=1",
                "SE-EU-27 | I1 D1 V1 V5 V2 V4 C1 X1 Y1 R2 | ISE | guard=0"})
        void invalidos(String id, String entradas, String esperado, String post) {
            comprobar(id, entradas, esperado, post);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SE-EU-28 a SE-EU-30: resto de estados de la cita y comentarios")
        @CsvSource(delimiter = '|', value = {
                "SE-EU-28 | I1 D1 V1 V5 V2 V4 C1 X4 Y1 R1 | END | guard=0",
                "SE-EU-29 | I1 D1 V1 V5 V2 V4 C1 X5 Y1 R1 | END | guard=0",
                "SE-EU-30 | I1 D1 V1 V5 V2 V4 C2 X1 Y1 R1 | OK(ENC-001) | guard=1"})
        void restoEstados(String id, String entradas, String esperado, String post) {
            comprobar(id, entradas, esperado, post);
        }

        @Test
        @DisplayName("SE-EU-31: sin datos de la encuesta")
        void sinDatos() {
            Entorno entorno = new Entorno("I1 D1 V1 V5 V2 V4 C1 X1 Y1 R1");
            DatosEncuestaInvalidosException e = assertThrows(DatosEncuestaInvalidosException.class,
                    () -> entorno.servicio().responder(CITA, null));
            assertEquals("Faltan los datos de la encuesta.", e.getMessage());
            assertEquals(0, entorno.encuestas.contar());
        }
    }

    // ------------------------------------------------------------------ SE · valores límite y conjetura

    @Nested
    @DisplayName("SE · Valores límite y conjetura de errores")
    class ValoresLimite {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SE-VL-01 a SE-VL-06: comentario (499, 500, 501) y valoraciones (0, 1, 2 / 4, 5, 6)")
        @CsvSource(delimiter = '|', value = {
                "SE-VL-01 | I1 D1 V1 V5 V2 V4 C5 X1 Y1 R1 | OK(ENC-001) | guard=1",
                "SE-VL-02 = SE-EU-03 | I1 D1 V1 V5 V2 V4 C6 X1 Y1 R1 | OK(ENC-001) | guard=1",
                "SE-VL-03 = SE-EU-23 | I1 D1 V1 V5 V2 V4 C7 X1 Y1 R1 | NI(comentario) | guard=0",
                "SE-VL-04 | I1 D1 V2 V2 V2 V2 C1 X1 Y1 R1 | OK(ENC-001) | guard=1",
                "SE-VL-05 | I1 D1 V4 V4 V4 V4 C1 X1 Y1 R1 | OK(ENC-001) | guard=1",
                "SE-VL-06 | I1 D1 V5 V5 V5 V5 C1 X1 Y1 R1 | OK(ENC-001) | guard=1"})
        void limites(String id, String entradas, String esperado, String post) {
            comprobar(id, entradas, esperado, post);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SE-CJ-01 a SE-CJ-03")
        @CsvSource(delimiter = '|', value = {
                "SE-CJ-01 | I1 D1 V1 V5 V2 V4 C9 X1 Y1 R1 | OK(ENC-001) | guard=1",
                "SE-CJ-02 | I1 D1 V1 V5 V2 V4 C3 X1 Y1 R1 | OK(ENC-001) | guard=1",
                "SE-CJ-03 | I2 D2 V1 V5 V2 V4 C8 X1 Y2 R1 | EYR | guard=1"})
        void conjetura(String id, String entradas, String esperado, String post) {
            comprobar(id, entradas, esperado, post);
        }

        @Test
        @DisplayName("SE-CJ-04: la segunda encuesta de otra cita se numera ENC-002")
        void numeracion() {
            Entorno entorno = new Entorno("I1 D1 V1 V5 V2 V4 C1 X1 Y1 R1");
            entorno.citas.guardar(new Cita("CIT-002", "SOL-002", DNI, "TAC", AHORA.minusDays(1), "Sala 1",
                    EstadoCita.REALIZADA));
            ServicioEncuestas servicio = entorno.servicio();
            assertEquals("ENC-001", servicio.responder(CITA, entorno.datos()).id());
            assertEquals("ENC-002", servicio.responder("CIT-002", entorno.datos()).id());
            assertEquals(2, entorno.encuestas.contar());
        }
    }

    // ------------------------------------------------------------------ SE · pairwise

    @ParameterizedTest(name = "{0}")
    @DisplayName("SE · Pairwise (40 casos, 600 pares)")
    @CsvFileSource(resources = "/cdu9/se-pairwise.csv", delimiter = '|', numLinesToSkip = 1)
    void pairwise(String id, String entradas, String esperado, String post) {
        comprobar(id, entradas, esperado, post);
    }

    // ------------------------------------------------------------------ SK y EM

    @Nested
    @DisplayName("SK · Constructores")
    class Constructores {

        @Test
        @DisplayName("SK-EU-01: sin repositorio de citas")
        void sinCitas() {
            assertThrows(NullPointerException.class,
                    () -> new ServicioEncuestasImpl(null, new EncuestaRepositorioEnMemoria(), RELOJ));
        }

        @Test
        @DisplayName("SK-EU-02: sin repositorio de encuestas")
        void sinEncuestas() {
            assertThrows(NullPointerException.class,
                    () -> new ServicioEncuestasImpl(new CitaRepositorioEnMemoria(), null, RELOJ));
        }

        @Test
        @DisplayName("SK-EU-03: sin reloj")
        void sinReloj() {
            assertThrows(NullPointerException.class,
                    () -> new ServicioEncuestasImpl(new CitaRepositorioEnMemoria(), new EncuestaRepositorioEnMemoria(),
                            null));
        }

        @Test
        @DisplayName("SK-EU-04: con el reloj del sistema")
        void relojDelSistema() {
            CitaRepositorioEnMemoria citas = new CitaRepositorioEnMemoria();
            citas.guardar(new Cita(CITA, "SOL-001", DNI, "TAC", AHORA, "Sala 1", EstadoCita.REALIZADA));
            Encuesta e = new ServicioEncuestasImpl(citas, new EncuestaRepositorioEnMemoria())
                    .responder(CITA, new DatosEncuesta(DNI, 5, 5, 5, 5, null));
            assertEquals(CITA, e.idCita());
        }
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("EM-VL-01 a EM-VL-03: media de las valoraciones")
    @CsvSource({"EM-VL-01, 1, 1, 1, 1, 1.0", "EM-VL-02, 5, 5, 5, 5, 5.0", "EM-VL-03, 1, 2, 4, 5, 3.0"})
    void media(String id, int a, int p, int n, int f, double media) {
        assertEquals(media, new Encuesta("ENC-001", CITA, DNI, a, p, n, f, null, AHORA).media(), id);
    }

    // ------------------------------------------------------------------ intérprete

    /**
     * Prepara el entorno según las entradas (I D A P N F C X Y R), llama a {@code responder} y compara el
     * resultado y la postcondición (encuestas guardadas).
     */
    static void comprobar(String id, String entradas, String esperado, String post) {
        Entorno entorno = new Entorno(entradas);
        String obtenido;
        try {
            Encuesta e = entorno.servicio().responder(entorno.idCita, entorno.datos());
            obtenido = "OK(" + e.id() + ")";
            Encuesta guardada = entorno.encuestas.buscarPorCita(CITA).orElseThrow();
            assertEquals(e, guardada, id + ": se guarda la encuesta devuelta");
            assertEquals(CITA, e.idCita(), id + ": cita sin espacios");
            assertEquals(DNI, e.dniPaciente(), id + ": DNI tal como está en la cita");
            assertEquals(List.of(entorno.v[2], entorno.v[3], entorno.v[4], entorno.v[5]),
                    List.of(e.atencion(), e.puntualidad(), e.instalaciones(), e.informacion()), id + ": valoraciones");
            assertEquals(GUARDADO.get(entorno.codigos[6]), e.comentario(), id + ": comentario guardado");
            assertEquals(AHORA, e.fechaRespuesta(), id + ": fecha de respuesta");
        } catch (DatosEncuestaInvalidosException e) {
            obtenido = "NI(" + campo(e.getMessage()) + ")";
        } catch (CitaNoEncontradaException e) {
            obtenido = "CNE";
        } catch (EncuestaNoDisponibleException e) {
            obtenido = "END";
        } catch (EncuestaYaRespondidaException e) {
            obtenido = "EYR";
            assertEquals("Ya ha respondido la encuesta de la cita " + CITA + ".", e.getMessage(), id);
        } catch (IllegalStateException e) {
            obtenido = "ISE";
        }
        assertEquals(esperado, obtenido, id);
        assertEquals(post, "guard=" + entorno.encuestas.contar(), id + ": Post.");
    }

    private static String campo(String mensaje) {
        if (mensaje.contains("código de la cita")) {
            return "cita";
        }
        if (mensaje.contains("DNI")) {
            return "dni";
        }
        if (mensaje.contains("comentario")) {
            return "comentario";
        }
        String pregunta = mensaje.contains("atención") ? "atencion"
                : mensaje.contains("puntualidad") ? "puntualidad"
                : mensaje.contains("instalaciones") ? "instalaciones"
                : mensaje.contains("información") ? "informacion" : mensaje;
        return pregunta + (mensaje.startsWith("Responda") ? "-falta" : "-rango");
    }

    /** Citas, encuestas y datos preparados según los códigos. */
    static final class Entorno {
        final String[] codigos;
        final Object[] v;
        final String idCita;
        final CitaRepositorioEnMemoria citas = new CitaRepositorioEnMemoria();
        final EncuestaRepositorio encuestas;

        Entorno(String entradas) {
            codigos = entradas.split(" ");
            v = new Object[codigos.length];
            for (int i = 0; i < 7; i++) {
                v[i] = VALORES.get(codigos[i]);
            }
            idCita = (String) v[0];
            EstadoCita estado = switch (codigos[7]) {
                case "X1" -> EstadoCita.REALIZADA;
                case "X3" -> EstadoCita.ASIGNADA;
                case "X4" -> EstadoCita.CONFIRMADA;
                case "X5" -> EstadoCita.CANCELADA;
                default -> null;
            };
            if (estado != null) {
                citas.guardar(new Cita(CITA, "SOL-001", DNI, "Resonancia", AHORA.minusDays(2), "Sala 2", estado));
            }
            EncuestaRepositorioEnMemoria memoria = new EncuestaRepositorioEnMemoria();
            if ("Y2".equals(codigos[8])) {
                memoria.guardar(new Encuesta("ENC-001", CITA, DNI, 3, 3, 3, 3, null, AHORA.minusDays(1)));
            }
            boolean falla = "R2".equals(codigos[9]);
            encuestas = new EncuestaRepositorio() {
                @Override
                public void guardar(Encuesta encuesta) {
                    if (falla) {
                        throw new IllegalStateException("BD caída");
                    }
                    memoria.guardar(encuesta);
                }

                @Override
                public Optional<Encuesta> buscarPorCita(String id) {
                    return memoria.buscarPorCita(id);
                }

                @Override
                public List<Encuesta> buscarTodas() {
                    return memoria.buscarTodas();
                }

                @Override
                public int contar() {
                    return memoria.contar();
                }
            };
        }

        DatosEncuesta datos() {
            return new DatosEncuesta((String) v[1], (Integer) v[2], (Integer) v[3], (Integer) v[4], (Integer) v[5],
                    (String) v[6]);
        }

        ServicioEncuestas servicio() {
            return new ServicioEncuestasImpl(citas, encuestas, RELOJ);
        }
    }
}
