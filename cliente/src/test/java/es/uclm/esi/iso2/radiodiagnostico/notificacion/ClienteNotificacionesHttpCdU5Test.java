package es.uclm.esi.iso2.radiodiagnostico.notificacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU5, unidades HN ({@code notificar}), HH ({@code historialPaciente}) y HU (constructores) de
 * {@link ClienteNotificacionesHttp}. El servidor es un HttpServer falso del JDK.
 * Diseño: docs/testing/CdU5-diseno-pruebas.md.
 */
@DisplayName("CdU5 · ClienteNotificacionesHttp")
class ClienteNotificacionesHttpCdU5Test {

    private static final String NOTIFICACION = "{\"id\":\"NOT-001\",\"dniPaciente\":\"12345678Z\",\"tipo\":\"GENERAL\","
            + "\"canal\":\"SMS\",\"destino\":\"600111222\",\"asunto\":\"A\",\"mensaje\":\"M\","
            + "\"fechaEnvio\":\"2026-12-02T10:30:00\"}";
    private static final NotificacionEnviada ENVIADA = new NotificacionEnviada("NOT-001", "12345678Z", "GENERAL",
            "SMS", "600111222", "A", "M", LocalDateTime.of(2026, 12, 2, 10, 30));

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

    /** H: respuesta del servidor (apartado 4.6 del diseño). */
    private void responder(String h, boolean historial) {
        switch (h) {
            case "H1" -> {
                codigo = historial ? 200 : 201;
                cuerpo = historial ? "{\"correcto\":true,\"mensaje\":\"1 notificación(es) encontradas.\",\"notificaciones\":["
                        + NOTIFICACION + "]}"
                        : "{\"correcto\":true,\"mensaje\":\"Notificación NOT-001 enviada.\",\"idNotificacion\":\"NOT-001\"}";
            }
            case "H2" -> {
                codigo = 200;
                cuerpo = "{\"correcto\":true,\"mensaje\":\"0 notificación(es) encontradas.\",\"notificaciones\":[]}";
            }
            case "H3" -> {
                codigo = 400;
                cuerpo = historial ? "{\"correcto\":false,\"mensaje\":\"El campo dni es obligatorio.\",\"notificaciones\":[]}"
                        : "{\"correcto\":false,\"mensaje\":\"El campo asunto es obligatorio.\",\"idNotificacion\":null}";
            }
            case "H4" -> { codigo = 500; cuerpo = "Server Error"; }
            case "H5" -> { codigo = 200; cuerpo = "null"; }
            case "H6" -> { codigo = 200; cuerpo = ""; }
            case "H7" -> { codigo = 200; cuerpo = "{}"; servidor.stop(0); }
            case "H8" -> { codigo = 200; cuerpo = "{\"correcto\":true,\"mensaje\":\"1 notificación(es) encontradas.\"}"; }
            case "H9" -> {
                codigo = historial ? 200 : 201;
                cuerpo = historial ? "{\"correcto\":true,\"mensaje\":\"1 notificación(es) encontradas.\",\"version\":2,"
                        + "\"notificaciones\":[" + NOTIFICACION.replace("}", ",\"leida\":false}") + "]}"
                        : "{\"correcto\":true,\"mensaje\":\"Notificación NOT-001 enviada.\",\"idNotificacion\":\"NOT-001\","
                        + "\"version\":2}";
            }
            default -> throw new IllegalArgumentException(h);
        }
    }

    @Nested
    @DisplayName("HN · Pairwise (= producto cartesiano): notificar")
    class Notificar {

        @ParameterizedTest(name = "{0}")
        @DisplayName("HN-PW-01 a HN-PW-14")
        @CsvSource(delimiter = '|', value = {
                "HN-PW-01 | Y1 H1 | ENVIADA",
                "HN-PW-02 | Y2 H1 | ENVIADA",
                "HN-PW-03 | Y1 H3 | RECHAZO",
                "HN-PW-04 | Y2 H3 | RECHAZO",
                "HN-PW-05 | Y1 H4 | ERROR",
                "HN-PW-06 | Y2 H4 | ERROR",
                "HN-PW-07 (PF-5) | Y1 H5 | ERROR",
                "HN-PW-08 (PF-5) | Y2 H5 | ERROR",
                "HN-PW-09 | Y1 H6 | ERROR",
                "HN-PW-10 | Y2 H6 | ERROR",
                "HN-PW-11 | Y1 H7 | ERROR",
                "HN-PW-12 | Y2 H7 | ERROR",
                "HN-PW-13 | Y1 H9 | ENVIADA",
                "HN-PW-14 | Y2 H9 | ENVIADA"})
        void notificar(String id, String entradas, String esperado) throws Exception {
            String[] e = entradas.split(" ");
            responder(e[1], false);
            DatosNotificacion datos = e[0].equals("Y1")
                    ? new DatosNotificacion("12345678Z", "SMS", "Recordatorio", "Traiga la tarjeta.")
                    : new DatosNotificacion("12345678Z", "APLICACION", "Cita \"urgente\"", "Línea 1\nLínea 2 ñ€");
            ClienteNotificacionesHttp cliente = new ClienteNotificacionesHttp(url());

            switch (esperado) {
                case "ENVIADA" -> assertEquals(new ResultadoNotificacion(true, "Notificación NOT-001 enviada.", "NOT-001"),
                        cliente.notificar(datos), id);
                case "RECHAZO" -> assertEquals(new ResultadoNotificacion(false, "El campo asunto es obligatorio.", null),
                        cliente.notificar(datos), id);
                case "ERROR" -> assertThrows(ErrorComunicacionException.class, () -> cliente.notificar(datos), id);
                default -> fail(esperado);
            }
            if (!e[1].equals("H7")) {
                assertEquals("POST", metodoRecibido, id);
                assertEquals("/notificaciones", rutaRecibida, id);
                assertEquals(datos, new com.fasterxml.jackson.databind.ObjectMapper()
                        .readValue(cuerpoRecibido, DatosNotificacion.class), id + ": el JSON enviado lleva los datos");
            }
        }
    }

    @Nested
    @DisplayName("HH · Pairwise: historial")
    class Historial {

        @ParameterizedTest(name = "{0}")
        @DisplayName("HH-PW-01 a HH-PW-18")
        @CsvSource(delimiter = '|', value = {
                "HH-PW-01 | P1 H1 | LISTA(1)",
                "HH-PW-02 | P2 H1 | LISTA(1)",
                "HH-PW-03 | P1 H2 | LISTA(0)",
                "HH-PW-04 | P2 H2 | LISTA(0)",
                "HH-PW-05 | P1 H3 | RECHAZO",
                "HH-PW-06 | P2 H3 | RECHAZO",
                "HH-PW-07 | P1 H4 | ERROR",
                "HH-PW-08 | P2 H4 | ERROR",
                "HH-PW-09 (PF-5) | P1 H5 | ERROR",
                "HH-PW-10 (PF-5) | P2 H5 | ERROR",
                "HH-PW-11 | P1 H6 | ERROR",
                "HH-PW-12 | P2 H6 | ERROR",
                "HH-PW-13 | P1 H7 | ERROR",
                "HH-PW-14 | P2 H7 | ERROR",
                "HH-PW-15 (PF-5) | P1 H8 | ERROR",
                "HH-PW-16 (PF-5) | P2 H8 | ERROR",
                "HH-PW-17 | P1 H9 | LISTA(1)",
                "HH-PW-18 | P2 H9 | LISTA(1)"})
        void historial(String id, String entradas, String esperado) {
            String[] e = entradas.split(" ");
            responder(e[1], true);
            String dni = e[0].equals("P1") ? "12345678Z" : "Ñ 1/2";
            ClienteNotificacionesHttp cliente = new ClienteNotificacionesHttp(url());

            if (esperado.equals("ERROR")) {
                assertThrows(ErrorComunicacionException.class, () -> cliente.historialPaciente(dni), id);
            } else {
                RespuestaListadoNotificaciones respuesta = cliente.historialPaciente(dni);
                switch (esperado) {
                    case "LISTA(1)" -> assertEquals(new RespuestaListadoNotificaciones(true,
                            "1 notificación(es) encontradas.", List.of(ENVIADA)), respuesta, id);
                    case "LISTA(0)" -> assertEquals(new RespuestaListadoNotificaciones(true,
                            "0 notificación(es) encontradas.", List.of()), respuesta, id);
                    case "RECHAZO" -> assertEquals(new RespuestaListadoNotificaciones(false,
                            "El campo dni es obligatorio.", List.of()), respuesta, id);
                    default -> fail(esperado);
                }
            }
            if (!e[1].equals("H7")) {
                assertEquals("GET", metodoRecibido, id);
                assertEquals(e[0].equals("P1") ? "/pacientes/12345678Z/notificaciones"
                        : "/pacientes/%C3%91%201%2F2/notificaciones", rutaRecibida, id);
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
                "HU-PW-07 (PF-6) | U4 W1 | ERROR",
                "HU-PW-08 | U4 W2 | NPE",
                "HU-PW-09 (PF-6) | U5 W1 | ERROR",
                "HU-PW-10 | U5 W2 | NPE"})
        void constructores(String id, String entradas, String esperado) {
            String[] e = entradas.split(" ");
            responder("H2", true);
            int puerto = servidor.getAddress().getPort();
            String u = switch (e[0]) {
                case "U1" -> url();
                case "U2" -> url() + "///";
                case "U3" -> null;
                case "U4" -> "localhost:" + puerto;
                case "U5" -> "http://local host:" + puerto;
                default -> throw new IllegalArgumentException(e[0]);
            };
            HttpClient http = e[1].equals("W1") ? HttpClient.newHttpClient() : null;
            switch (esperado) {
                case "NPE" -> assertThrows(NullPointerException.class, () -> new ClienteNotificacionesHttp(u, http), id);
                case "FUNCIONA" -> {
                    assertTrue(new ClienteNotificacionesHttp(u, http).historialPaciente("12345678Z").correcto(), id);
                    assertEquals("/pacientes/12345678Z/notificaciones", rutaRecibida, id + ": sin barras repetidas");
                }
                case "ERROR" -> {
                    ClienteNotificacionesHttp cliente = new ClienteNotificacionesHttp(u, http);
                    assertThrows(ErrorComunicacionException.class, () -> cliente.historialPaciente("12345678Z"), id);
                    assertThrows(ErrorComunicacionException.class, () -> cliente.notificar(
                            new DatosNotificacion("12345678Z", "SMS", "A", "M")), id);
                }
                default -> fail(esperado);
            }
        }
    }
}
