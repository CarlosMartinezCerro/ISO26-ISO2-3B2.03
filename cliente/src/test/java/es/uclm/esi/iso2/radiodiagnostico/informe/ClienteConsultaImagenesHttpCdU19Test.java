package es.uclm.esi.iso2.radiodiagnostico.informe;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU19, unidades HL ({@code obtenerImagenesPaciente}), HI ({@code obtenerImagen}) y HU (constructores)
 * de {@link ClienteConsultaImagenesHttp}. Diseño: docs/testing/CdU19-diseno-pruebas.md.
 * El servidor es un HttpServer falso del JDK.
 */
@DisplayName("CdU19 · ClienteConsultaImagenesHttp")
class ClienteConsultaImagenesHttpCdU19Test {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 11, 2, 9, 30);
    private static final String RESUMEN = "{\"id\":\"IMG-002\",\"idInforme\":\"INF-002\",\"tipoPrueba\":\"TAC\","
            + "\"fechaCreacion\":\"2026-11-02T09:30:00\",\"nombreFichero\":\"craneo.dcm\"}";
    private static final String IMAGEN = "{\"id\":\"IMG-002\",\"idInforme\":\"INF-002\",\"dniPaciente\":\"12345678Z\","
            + "\"tipoPrueba\":\"TAC\",\"fechaCreacion\":\"2026-11-02T09:30:00\",\"nombreFichero\":\"craneo.dcm\","
            + "\"contenido\":\"AQID\",\"referenciaPacs\":\"pacs://IMG-002\"}";

    private HttpServer servidor;
    private String rutaRecibida;
    private boolean recibioCabeceraMedico;
    private String metodoRecibido;
    private int codigo;
    private String cuerpo;

    @BeforeEach
    void arrancarServidorFalso() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        servidor.createContext("/", intercambio -> {
            rutaRecibida = intercambio.getRequestURI().getRawPath();
            metodoRecibido = intercambio.getRequestMethod();
            recibioCabeceraMedico = intercambio.getRequestHeaders().containsKey("X-Medico");
            byte[] respuesta = cuerpo.getBytes(StandardCharsets.UTF_8);
            intercambio.sendResponseHeaders(codigo, respuesta.length == 0 ? -1 : respuesta.length);
            try (OutputStream salida = intercambio.getResponseBody()) {
                salida.write(respuesta);
            }
        });
        servidor.start();
    }

    @AfterEach
    void pararServidorFalso() {
        servidor.stop(0);
    }

    private String url() {
        return "http://localhost:" + servidor.getAddress().getPort();
    }

    /** Prepara la respuesta del servidor según el código H (apartado 4 del diseño). */
    private void responder(String h, boolean listado) {
        switch (h) {
            case "H1" -> {
                codigo = 200;
                cuerpo = listado
                        ? "{\"correcto\":true,\"mensaje\":\"1 imagen(es) encontradas.\",\"imagenes\":[" + RESUMEN + "]}"
                        : "{\"correcto\":true,\"mensaje\":\"Imagen recuperada.\",\"imagen\":" + IMAGEN + "}";
            }
            case "H2" -> {
                codigo = 200;
                cuerpo = "{\"correcto\":true,\"mensaje\":\"El paciente no tiene imágenes disponibles.\",\"imagenes\":[]}";
            }
            case "H3" -> {
                codigo = 400;
                cuerpo = listado
                        ? "{\"correcto\":false,\"mensaje\":\"El campo médico es obligatorio.\",\"imagenes\":[]}"
                        : "{\"correcto\":false,\"mensaje\":\"No existe la imagen IMG-002.\",\"imagen\":null}";
            }
            case "H4" -> { codigo = 500; cuerpo = "Server Error"; }
            case "H5" -> { codigo = 200; cuerpo = "null"; }
            case "H6" -> { codigo = 200; cuerpo = ""; }
            case "H7" -> { codigo = 200; cuerpo = "{}"; servidor.stop(0); }
            case "H8" -> {
                codigo = 200;
                cuerpo = listado ? "{\"correcto\":true,\"mensaje\":\"1 imagen(es) encontradas.\"}"
                        : "{\"correcto\":true,\"mensaje\":\"Imagen recuperada.\"}";
            }
            case "H9" -> {
                codigo = 200;
                cuerpo = listado
                        ? "{\"correcto\":true,\"mensaje\":\"1 imagen(es) encontradas.\",\"version\":2,\"imagenes\":["
                                + RESUMEN.replace("}", ",\"idMedico\":\"MED-001\"}") + "]}"
                        : "{\"correcto\":true,\"mensaje\":\"Imagen recuperada.\",\"imagen\":"
                                + IMAGEN.replace("}", ",\"idMedico\":\"MED-001\"}") + "}";
            }
            default -> throw new IllegalArgumentException(h);
        }
    }

    private static String medico(String m) {
        return m.equals("M1") ? "MED-001" : null;
    }

    @Nested
    @DisplayName("HL · Pairwise: imágenes del paciente")
    class Listado {

        @ParameterizedTest(name = "{0}")
        @DisplayName("HL-PW-01 a HL-PW-18")
        @CsvSource(delimiter = '|', value = {
                "HL-PW-01 | M1 P1 H1 | LISTA(1)",
                "HL-PW-02 | M2 P2 H1 | LISTA(1)",
                "HL-PW-03 | M1 P2 H2 | LISTA(0)",
                "HL-PW-04 | M2 P1 H2 | LISTA(0)",
                "HL-PW-05 | M1 P1 H3 | RECHAZO",
                "HL-PW-06 | M2 P2 H3 | RECHAZO",
                "HL-PW-07 | M1 P2 H4 | ERROR",
                "HL-PW-08 | M2 P1 H4 | ERROR",
                "HL-PW-09 (PF-4) | M1 P1 H5 | ERROR",
                "HL-PW-10 (PF-4) | M2 P2 H5 | ERROR",
                "HL-PW-11 | M1 P2 H6 | ERROR",
                "HL-PW-12 | M2 P1 H6 | ERROR",
                "HL-PW-13 | M1 P1 H7 | ERROR",
                "HL-PW-14 | M2 P2 H7 | ERROR",
                "HL-PW-15 (PF-4) | M1 P2 H8 | ERROR",
                "HL-PW-16 (PF-4) | M2 P1 H8 | ERROR",
                "HL-PW-17 | M1 P1 H9 | LISTA(1)",
                "HL-PW-18 | M2 P2 H9 | LISTA(1)"})
        void listado(String id, String entradas, String esperado) {
            String[] e = entradas.split(" ");
            responder(e[2], true);
            String dni = e[1].equals("P1") ? "12345678Z" : "Ñ 1/2";
            ClienteConsultaImagenesHttp cliente = new ClienteConsultaImagenesHttp(url());

            if (esperado.equals("ERROR")) {
                assertThrows(ErrorComunicacionException.class,
                        () -> cliente.obtenerImagenesPaciente(medico(e[0]), dni), id);
            } else {
                RespuestaListadoImagenes respuesta = cliente.obtenerImagenesPaciente(medico(e[0]), dni);
                switch (esperado) {
                    case "LISTA(1)" -> {
                        assertTrue(respuesta.correcto(), id);
                        assertEquals(List.of(new ResumenImagen("IMG-002", "INF-002", "TAC", FECHA, "craneo.dcm")),
                                respuesta.imagenes(), id);
                    }
                    case "LISTA(0)" -> {
                        assertTrue(respuesta.correcto(), id);
                        assertEquals(List.of(), respuesta.imagenes(), id);
                    }
                    case "RECHAZO" -> {
                        assertFalse(respuesta.correcto(), id);
                        assertEquals("El campo médico es obligatorio.", respuesta.mensaje(), id);
                    }
                    default -> fail(esperado);
                }
            }
            if (!e[2].equals("H7")) {
                assertEquals("GET", metodoRecibido, id);
                assertEquals(e[1].equals("P1") ? "/pacientes/12345678Z/imagenes"
                        : "/pacientes/%C3%91%201%2F2/imagenes", rutaRecibida, id + ": ruta");
                assertFalse(recibioCabeceraMedico, id + ": la identidad procede de la cookie de sesión");
            }
        }

        @Test
        @DisplayName("HL-EU-01: hilo interrumpido; se conserva la interrupción")
        void hiloInterrumpido() {
            responder("H1", true);
            ClienteConsultaImagenesHttp cliente = new ClienteConsultaImagenesHttp(url());
            Thread.currentThread().interrupt();
            try {
                assertThrows(ErrorComunicacionException.class,
                        () -> cliente.obtenerImagenesPaciente("MED-001", "12345678Z"));
                assertTrue(Thread.currentThread().isInterrupted());
            } finally {
                Thread.interrupted();
            }
        }
    }

    @Nested
    @DisplayName("HI · Pairwise: una imagen")
    class Consulta {

        @ParameterizedTest(name = "{0}")
        @DisplayName("HI-PW-01 a HI-PW-16")
        @CsvSource(delimiter = '|', value = {
                "HI-PW-01 | M1 G1 H1 | IMAGEN",
                "HI-PW-02 | M2 G2 H1 | IMAGEN",
                "HI-PW-03 | M1 G2 H3 | RECHAZO",
                "HI-PW-04 | M2 G1 H3 | RECHAZO",
                "HI-PW-05 | M1 G1 H4 | ERROR",
                "HI-PW-06 | M2 G2 H4 | ERROR",
                "HI-PW-07 (PF-4) | M1 G2 H5 | ERROR",
                "HI-PW-08 (PF-4) | M2 G1 H5 | ERROR",
                "HI-PW-09 | M1 G1 H6 | ERROR",
                "HI-PW-10 | M2 G2 H6 | ERROR",
                "HI-PW-11 | M1 G2 H7 | ERROR",
                "HI-PW-12 | M2 G1 H7 | ERROR",
                "HI-PW-13 (PF-4) | M1 G1 H8 | ERROR",
                "HI-PW-14 (PF-4) | M2 G2 H8 | ERROR",
                "HI-PW-15 | M1 G2 H9 | IMAGEN",
                "HI-PW-16 | M2 G1 H9 | IMAGEN"})
        void consulta(String id, String entradas, String esperado) {
            String[] e = entradas.split(" ");
            responder(e[2], false);
            String idImagen = e[1].equals("G1") ? "IMG-002" : "IMG ñ/2";
            ClienteConsultaImagenesHttp cliente = new ClienteConsultaImagenesHttp(url());

            if (esperado.equals("ERROR")) {
                assertThrows(ErrorComunicacionException.class, () -> cliente.obtenerImagen(medico(e[0]), idImagen), id);
            } else {
                RespuestaConsultaImagen respuesta = cliente.obtenerImagen(medico(e[0]), idImagen);
                if (esperado.equals("IMAGEN")) {
                    assertTrue(respuesta.correcto(), id);
                    ImagenConsultada imagen = respuesta.imagen();
                    assertEquals("IMG-002", imagen.id(), id);
                    assertEquals("12345678Z", imagen.dniPaciente(), id);
                    assertEquals(FECHA, imagen.fechaCreacion(), id);
                    assertEquals("pacs://IMG-002", imagen.referenciaPacs(), id);
                    assertArrayEquals(new byte[] {1, 2, 3}, imagen.contenido(), id + ": Base64 decodificado");
                } else {
                    assertFalse(respuesta.correcto(), id);
                    assertEquals("No existe la imagen IMG-002.", respuesta.mensaje(), id);
                    assertNull(respuesta.imagen(), id);
                }
            }
            if (!e[2].equals("H7")) {
                assertEquals(e[1].equals("G1") ? "/imagenes/IMG-002" : "/imagenes/IMG%20%C3%B1%2F2", rutaRecibida, id);
                assertFalse(recibioCabeceraMedico, id + ": la identidad procede de la cookie de sesión");
            }
        }
    }

    @Nested
    @DisplayName("HU · Pairwise (= producto cartesiano): constructores")
    class Constructores {

        @ParameterizedTest(name = "{0}")
        @DisplayName("HU-PW-01 a HU-PW-10")
        @CsvSource(delimiter = '|', value = {
                "HU-PW-01 | U1 W1 | FUNCIONA",
                "HU-PW-02 | U1 W2 | NPE",
                "HU-PW-03 | U2 W1 | FUNCIONA",
                "HU-PW-04 | U2 W2 | NPE",
                "HU-PW-05 | U3 W1 | NPE",
                "HU-PW-06 | U3 W2 | NPE",
                "HU-PW-07 (PF-5) | U4 W1 | ERROR",
                "HU-PW-08 | U4 W2 | NPE",
                "HU-PW-09 (PF-5) | U5 W1 | ERROR",
                "HU-PW-10 | U5 W2 | NPE"})
        void constructores(String id, String entradas, String esperado) {
            String[] e = entradas.split(" ");
            responder("H2", true);
            String u = switch (e[0]) {
                case "U1" -> url();
                case "U2" -> url() + "///";
                case "U3" -> null;
                case "U4" -> "localhost:" + servidor.getAddress().getPort();
                case "U5" -> "http://local host:" + servidor.getAddress().getPort();
                default -> throw new IllegalArgumentException(e[0]);
            };
            HttpClient http = e[1].equals("W1") ? HttpClient.newHttpClient() : null;

            switch (esperado) {
                case "NPE" -> assertThrows(NullPointerException.class, () -> new ClienteConsultaImagenesHttp(u, http), id);
                case "FUNCIONA" -> {
                    assertTrue(new ClienteConsultaImagenesHttp(u, http)
                            .obtenerImagenesPaciente("MED-001", "12345678Z").correcto(), id);
                    assertEquals("/pacientes/12345678Z/imagenes", rutaRecibida, id + ": sin barras repetidas");
                }
                case "ERROR" -> {
                    ClienteConsultaImagenesHttp cliente = new ClienteConsultaImagenesHttp(u, http);
                    assertThrows(ErrorComunicacionException.class,
                            () -> cliente.obtenerImagenesPaciente("MED-001", "12345678Z"), id);
                }
                default -> fail(esperado);
            }
        }

        @Test
        @DisplayName("HU-EU-01 y HU-EU-02: constructor con el HttpClient por defecto")
        void constructorPorDefecto() {
            responder("H2", true);
            assertTrue(new ClienteConsultaImagenesHttp(url()).obtenerImagenesPaciente("MED-001", "12345678Z").correcto());
            assertThrows(NullPointerException.class, () -> new ClienteConsultaImagenesHttp(null));
        }
    }
}
