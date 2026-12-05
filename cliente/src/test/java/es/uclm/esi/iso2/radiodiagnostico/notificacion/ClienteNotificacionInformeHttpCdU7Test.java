package es.uclm.esi.iso2.radiodiagnostico.notificacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
 * CdU7, unidades HI ({@code notificarInforme}) y HU (constructores) de {@link ClienteNotificacionInformeHttp}.
 * El servidor es un HttpServer falso del JDK. Diseño: docs/testing/CdU7-diseno-pruebas.md.
 */
@DisplayName("CdU7 · ClienteNotificacionInformeHttp")
class ClienteNotificacionInformeHttpCdU7Test {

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
    @DisplayName("HI · Each use: respuesta del servidor")
    class Respuestas {

        @ParameterizedTest(name = "{0}")
        @DisplayName("HI-EU-01 a HI-EU-03: respuestas válidas")
        @CsvSource(delimiter = '|', value = {
                "HI-EU-01 = HI-DC-01 | 201 | {\"correcto\":true,\"mensaje\":\"Avisado\",\"idNotificacion\":\"NOT-001\"} | true | Avisado | NOT-001",
                "HI-EU-02 | 400 | {\"correcto\":false,\"mensaje\":\"No existe o no es valido el informe con id 7.\",\"idNotificacion\":null} | false | No existe o no es valido el informe con id 7. | ''",
                "HI-EU-03 | 201 | {\"correcto\":true,\"mensaje\":\"Avisado\",\"idNotificacion\":\"NOT-001\",\"extra\":1} | true | Avisado | NOT-001"})
        void validas(String id, int codigoHttp, String json, boolean correcto, String mensaje, String idNot) {
            codigo = codigoHttp;
            cuerpo = json;
            ResultadoNotificacion r = new ClienteNotificacionInformeHttp(url()).notificarInforme(7, "SMS");
            assertEquals(new ResultadoNotificacion(correcto, mensaje, idNot.isEmpty() ? null : idNot), r, id);
            assertEquals("/informes/7/notificaciones", rutaRecibida, id);
            assertEquals("POST", metodoRecibido, id);
            assertEquals("{\"canal\":\"SMS\"}", cuerpoRecibido, id);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("HI-EU-04 a HI-EU-09: respuestas no válidas → ErrorComunicacionException")
        @CsvSource(delimiter = '|', value = {
                "HI-EU-04 = HI-DC-02 | 200 | null",
                "HI-EU-05 | 200 | ''",
                "HI-EU-06 | 500 | <html>Server Error</html>",
                "HI-EU-07 | 200 | {}",
                "HI-EU-08 | 201 | {\"correcto\":true}",
                "HI-EU-09 | 400 | {\"correcto\":false,\"mensaje\":\"  \"}"})
        void noValidas(String id, int codigoHttp, String json) {
            codigo = codigoHttp;
            cuerpo = json;
            ClienteNotificacionInformeHttp cliente = new ClienteNotificacionInformeHttp(url());
            assertThrows(ErrorComunicacionException.class, () -> cliente.notificarInforme(7, "SMS"), id);
        }
    }

    @Nested
    @DisplayName("HI · Valores de entrada")
    class Entradas {

        @ParameterizedTest(name = "{0}")
        @DisplayName("HI-VL-01 a HI-VL-04: número de informe y canal tal cual")
        @CsvSource(delimiter = '|', nullValues = "NULL", value = {
                "HI-VL-01 | 1 | APLICACION | /informes/1/notificaciones | {\"canal\":\"APLICACION\"}",
                "HI-VL-02 | 9223372036854775807 | SMS | /informes/9223372036854775807/notificaciones | {\"canal\":\"SMS\"}",
                "HI-VL-03 | -1 | SMS | /informes/-1/notificaciones | {\"canal\":\"SMS\"}",
                "HI-CJ-01 | 7 | NULL | /informes/7/notificaciones | {\"canal\":null}"})
        void entradas(String id, long informe, String canal, String ruta, String json) {
            codigo = 400;
            cuerpo = "{\"correcto\":false,\"mensaje\":\"x\"}";
            new ClienteNotificacionInformeHttp(url()).notificarInforme(informe, canal);
            assertEquals(ruta, rutaRecibida, id);
            assertEquals(json, cuerpoRecibido, id);
        }

        @Test
        @DisplayName("HI-CJ-02: barras al final de la URL del servidor")
        void barrasFinales() {
            codigo = 201;
            cuerpo = "{\"correcto\":true,\"mensaje\":\"Avisado\",\"idNotificacion\":\"NOT-001\"}";
            new ClienteNotificacionInformeHttp(url() + "///").notificarInforme(7, "SMS");
            assertEquals("/informes/7/notificaciones", rutaRecibida);
        }
    }

    @Nested
    @DisplayName("HI · Fallos de comunicación")
    class Fallos {

        @Test
        @DisplayName("HI-EU-10 = HI-DC-03: servidor parado")
        void servidorParado() {
            String direccion = url();
            servidor.stop(0);
            ErrorComunicacionException e = assertThrows(ErrorComunicacionException.class,
                    () -> new ClienteNotificacionInformeHttp(direccion).notificarInforme(7, "SMS"));
            assertInstanceOf(IOException.class, e.getCause());
        }

        @Test
        @DisplayName("HI-EU-11: dirección que no es una URL")
        void urlNoValida() {
            assertThrows(ErrorComunicacionException.class,
                    () -> new ClienteNotificacionInformeHttp("localhost:7070").notificarInforme(7, "SMS"));
        }

        @Test
        @DisplayName("HI-EU-12: hilo interrumpido")
        void interrumpido() {
            codigo = 201;
            cuerpo = "{\"correcto\":true,\"mensaje\":\"Avisado\",\"idNotificacion\":\"NOT-001\"}";
            Thread.currentThread().interrupt();
            try {
                assertThrows(ErrorComunicacionException.class,
                        () -> new ClienteNotificacionInformeHttp(url()).notificarInforme(7, "SMS"));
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
            assertThrows(NullPointerException.class, () -> new ClienteNotificacionInformeHttp(null));
        }

        @Test
        @DisplayName("HU-EU-02: sin cliente HTTP")
        void sinHttp() {
            assertThrows(NullPointerException.class, () -> new ClienteNotificacionInformeHttp("http://x", null));
        }

        @Test
        @DisplayName("HU-EU-03: con cliente HTTP propio")
        void conHttp() {
            codigo = 201;
            cuerpo = "{\"correcto\":true,\"mensaje\":\"Avisado\",\"idNotificacion\":\"NOT-001\"}";
            assertFalse(new ClienteNotificacionInformeHttp(url(), HttpClient.newHttpClient())
                    .notificarInforme(7, "SMS").mensaje().isBlank());
        }
    }
}
