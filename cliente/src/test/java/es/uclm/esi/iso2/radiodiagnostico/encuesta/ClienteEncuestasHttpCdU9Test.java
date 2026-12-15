package es.uclm.esi.iso2.radiodiagnostico.encuesta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU9, unidades HE ({@code responder}) y HU (constructores) de {@link ClienteEncuestasHttp}. El servidor es
 * un HttpServer falso del JDK. Diseño: docs/testing/CdU9-diseno-pruebas.md.
 */
@DisplayName("CdU9 · ClienteEncuestasHttp")
class ClienteEncuestasHttpCdU9Test {

    static final DatosEncuesta DATOS = new DatosEncuesta("CIT-001", "12345678Z", 5, 4, 2, 1, "Bien");
    static final String OK = "{\"correcto\":true,\"mensaje\":\"Gracias\",\"idEncuesta\":\"ENC-001\"}";

    private HttpServer servidor;
    private String rutaRecibida;
    private String metodoRecibido;
    private String cuerpoRecibido;
    private int codigo;
    private String cuerpo;

    @BeforeEach
    void arrancarServidorFalso() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        servidor.createContext("/", intercambio -> {
            rutaRecibida = intercambio.getRequestURI().getRawPath();
            metodoRecibido = intercambio.getRequestMethod();
            cuerpoRecibido = new String(intercambio.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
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

    @Nested
    @DisplayName("HE · Each use: respuesta del servidor")
    class Respuestas {

        @ParameterizedTest(name = "{0}")
        @DisplayName("HE-EU-01 a HE-EU-03: respuestas válidas")
        @CsvSource(delimiter = '|', value = {
                "HE-EU-01 = HE-DC-01 | 201 | {\"correcto\":true,\"mensaje\":\"Gracias\",\"idEncuesta\":\"ENC-001\"} | true | Gracias | ENC-001",
                "HE-EU-02 | 400 | {\"correcto\":false,\"mensaje\":\"Ya ha respondido la encuesta de la cita CIT-001.\",\"idEncuesta\":null} | false | Ya ha respondido la encuesta de la cita CIT-001. | ''",
                "HE-EU-03 | 201 | {\"correcto\":true,\"mensaje\":\"Gracias\",\"idEncuesta\":\"ENC-001\",\"extra\":1} | true | Gracias | ENC-001"})
        void validas(String id, int codigoHttp, String json, boolean correcto, String mensaje, String idEnc) {
            codigo = codigoHttp;
            cuerpo = json;
            ResultadoEncuesta r = new ClienteEncuestasHttp(url()).responder(DATOS);
            assertEquals(new ResultadoEncuesta(correcto, mensaje, idEnc.isEmpty() ? null : idEnc), r, id);
            assertEquals("/citas/CIT-001/encuesta", rutaRecibida, id);
            assertEquals("POST", metodoRecibido, id);
            assertEquals("{\"dniPaciente\":\"12345678Z\",\"atencion\":5,\"puntualidad\":4,\"instalaciones\":2,"
                    + "\"informacion\":1,\"comentario\":\"Bien\"}", cuerpoRecibido, id);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("HE-EU-04 a HE-EU-09: respuestas no válidas → ErrorComunicacionException")
        @CsvSource(delimiter = '|', value = {
                "HE-EU-04 = HE-DC-02 | 200 | null",
                "HE-EU-05 | 200 | ''",
                "HE-EU-06 | 500 | <html>Server Error</html>",
                "HE-EU-07 | 200 | {}",
                "HE-EU-08 | 201 | {\"correcto\":true}",
                "HE-EU-09 | 400 | {\"correcto\":false,\"mensaje\":\"  \"}"})
        void noValidas(String id, int codigoHttp, String json) {
            codigo = codigoHttp;
            cuerpo = json;
            ClienteEncuestasHttp cliente = new ClienteEncuestasHttp(url());
            assertThrows(ErrorComunicacionException.class, () -> cliente.responder(DATOS), id);
        }
    }

    @Nested
    @DisplayName("HE · Valores de entrada")
    class Entradas {

        @Test
        @DisplayName("HE-CJ-01: código de cita con espacios y barra se codifica en la ruta")
        void citaCodificada() {
            codigo = 201;
            cuerpo = OK;
            new ClienteEncuestasHttp(url()).responder(new DatosEncuesta("CIT 0/1", "12345678Z", 5, 5, 5, 5, null));
            assertEquals("/citas/CIT%200%2F1/encuesta", rutaRecibida);
        }

        @Test
        @DisplayName("HE-CJ-02: valoraciones y comentario null se envían como null")
        void nulos() {
            codigo = 400;
            cuerpo = "{\"correcto\":false,\"mensaje\":\"Responda a la pregunta de atención recibida.\"}";
            new ClienteEncuestasHttp(url()).responder(new DatosEncuesta("CIT-001", null, null, null, null, null, null));
            assertEquals("{\"dniPaciente\":null,\"atencion\":null,\"puntualidad\":null,\"instalaciones\":null,"
                    + "\"informacion\":null,\"comentario\":null}", cuerpoRecibido);
        }

        @Test
        @DisplayName("HE-CJ-03: barras al final de la URL del servidor")
        void barrasFinales() {
            codigo = 201;
            cuerpo = OK;
            new ClienteEncuestasHttp(url() + "///").responder(DATOS);
            assertEquals("/citas/CIT-001/encuesta", rutaRecibida);
        }

        @Test
        @DisplayName("HE-EU-10 y HE-EU-11: sin datos o sin código de cita → IllegalArgumentException")
        void sinDatos() {
            ClienteEncuestasHttp cliente = new ClienteEncuestasHttp(url());
            assertThrows(IllegalArgumentException.class, () -> cliente.responder(null));
            assertThrows(IllegalArgumentException.class,
                    () -> cliente.responder(new DatosEncuesta(null, "12345678Z", 5, 5, 5, 5, null)));
        }
    }

    @Nested
    @DisplayName("HE · Fallos de comunicación")
    class Fallos {

        @Test
        @DisplayName("HE-EU-12 = HE-DC-03: servidor parado")
        void servidorParado() {
            String direccion = url();
            servidor.stop(0);
            ErrorComunicacionException e = assertThrows(ErrorComunicacionException.class,
                    () -> new ClienteEncuestasHttp(direccion).responder(DATOS));
            assertInstanceOf(IOException.class, e.getCause());
        }

        @Test
        @DisplayName("HE-EU-13: dirección que no es una URL")
        void urlNoValida() {
            assertThrows(ErrorComunicacionException.class,
                    () -> new ClienteEncuestasHttp("localhost:7070").responder(DATOS));
        }

        @Test
        @DisplayName("HE-EU-14: hilo interrumpido")
        void interrumpido() {
            codigo = 201;
            cuerpo = OK;
            Thread.currentThread().interrupt();
            try {
                assertThrows(ErrorComunicacionException.class, () -> new ClienteEncuestasHttp(url()).responder(DATOS));
                assertTrue(Thread.interrupted(), "se conserva la marca de interrupción");
            } finally {
                Thread.interrupted();
            }
        }
    }

    @Nested
    @DisplayName("HU · Constructores")
    class Constructores {

        @Test
        @DisplayName("HU-EU-01: sin URL")
        void sinUrl() {
            assertThrows(NullPointerException.class, () -> new ClienteEncuestasHttp(null));
        }

        @Test
        @DisplayName("HU-EU-02: sin cliente HTTP")
        void sinHttp() {
            assertThrows(NullPointerException.class, () -> new ClienteEncuestasHttp("http://x", null));
        }

        @Test
        @DisplayName("HU-EU-03: con cliente HTTP propio")
        void conHttp() {
            codigo = 201;
            cuerpo = OK;
            assertEquals("Gracias", new ClienteEncuestasHttp(url(), HttpClient.newHttpClient()).responder(DATOS).mensaje());
        }
    }
}
