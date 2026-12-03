package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU3 · ClienteCambioCitasHttp")
class ClienteCambioCitasHttpCdU3Test {

    private static final DatosCambioCita DATOS = new DatosCambioCita(
            "12345678Z", LocalDateTime.of(2026, 12, 5, 9, 30), "Motivo");

    @Nested
    @DisplayName("CH · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CH-EU · Solicitar cambio por HTTP")
        @CsvFileSource(resources = "/cdu3/http-cambio-cases.csv", delimiter = '|', numLinesToSkip = 1)
        void solicitarCambio(String id, String escenario) {
            HttpClientFalsoCdU3 http = new HttpClientFalsoCdU3();
            configurar(http, escenario);
            ClienteCambioCitasHttp cliente = new ClienteCambioCitasHttp(
                    escenario.equals("INVALID_URL") ? "http://[bad" : "http://localhost:7070/",
                    http);
            comprobarResultado(id, escenario, cliente, http,
                    escenario.equals("SPECIAL_ID") ? "CITA/1 A" : "CITA-1");
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CH-CN-01..02 · Dependencias obligatorias")
        @CsvFileSource(resources = "/cdu3/http-cambio-constructors.csv", delimiter = '|',
                numLinesToSkip = 1)
        void constructor(String id, String dependencia) {
            HttpClientFalsoCdU3 http = new HttpClientFalsoCdU3();
            switch (dependencia) {
                case "URL" -> assertThrows(NullPointerException.class,
                        () -> new ClienteCambioCitasHttp(null, http), id);
                case "HTTP" -> assertThrows(NullPointerException.class,
                        () -> new ClienteCambioCitasHttp("http://localhost:7070", null), id);
                default -> throw new IllegalArgumentException(dependencia);
            }
        }
    }

    @Nested
    @DisplayName("CH · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CH-PW-01 a CH-PW-09")
        @CsvFileSource(resources = "/cdu3/http-cambio-pairwise.csv", delimiter = '|', numLinesToSkip = 1)
        void solicitarCambioPairwise(String id, String url, String estado, String cuerpo,
                                     String citaId, String esperado) {
            String escenario;
            if (url.equals("INVALIDA")) {
                escenario = "INVALID_URL";
            } else if (esperado.equals("OK")) {
                escenario = estado.equals("CREATED") ? "SUCCESS" : "REJECTION";
            } else if (cuerpo.equals("MALFORMADO")) {
                escenario = "MALFORMED";
            } else if (cuerpo.equals("VACIO")) {
                escenario = "EMPTY";
            } else if (estado.equals("OTRO")) {
                escenario = "BAD_STATUS";
            } else {
                throw new IllegalArgumentException(esperado);
            }
            HttpClientFalsoCdU3 http = new HttpClientFalsoCdU3();
            configurar(http, escenario);
            http.codigo = switch (estado) {
                case "CREATED" -> 201;
                case "BAD_REQUEST" -> 400;
                case "OTRO" -> 500;
                default -> throw new IllegalArgumentException(estado);
            };
            http.cuerpo = cuerpoRespuesta(cuerpo);
            ClienteCambioCitasHttp cliente = new ClienteCambioCitasHttp(
                    url.equals("INVALIDA") ? "http://[bad" : "http://localhost:7070", http);

            comprobarResultado(id, escenario, cliente, http,
                    citaId.equals("ESPACIO") ? "CITA/1 A" : "CITA-1");
        }
    }

    private static void comprobarResultado(String id, String escenario,
                                           ClienteCambioCitasHttp cliente,
                                           HttpClientFalsoCdU3 http, String idCita) {
        switch (escenario) {
            case "SUCCESS", "SPECIAL_ID" -> {
                assertEquals(new ResultadoCambioCita(true, "pendiente", "CAMBIO-1"),
                        cliente.solicitarCambio(idCita, DATOS), id);
                assertEquals("POST", http.peticion.method(), id);
                assertEquals("application/json",
                        http.peticion.headers().firstValue("Content-Type").orElseThrow(), id);
                String esperado = idCita.equals("CITA/1 A")
                        ? "/citas/CITA%2F1%20A/cambios" : "/citas/CITA-1/cambios";
                assertEquals(esperado, http.peticion.uri().getRawPath(), id);
            }
            case "REJECTION" -> assertEquals(
                    new ResultadoCambioCita(false, "rechazado", null),
                    cliente.solicitarCambio(idCita, DATOS), id);
            case "JSON_NULL" -> assertNull(cliente.solicitarCambio(idCita, DATOS), id);
            case "EMPTY", "MALFORMED", "BAD_STATUS", "NETWORK", "INVALID_URL" ->
                    assertThrows(ErrorComunicacionException.class,
                            () -> cliente.solicitarCambio(idCita, DATOS), id);
            case "INTERRUPTED" -> {
                try {
                    assertThrows(ErrorComunicacionException.class,
                            () -> cliente.solicitarCambio(idCita, DATOS), id);
                    assertTrue(Thread.currentThread().isInterrupted(), id);
                } finally {
                    Thread.interrupted();
                }
            }
            default -> throw new IllegalArgumentException(escenario);
        }
        if (escenario.equals("INVALID_URL")) {
            assertNull(http.peticion, id + ": una URL no válida no se envía");
        }
    }

    private static void configurar(HttpClientFalsoCdU3 http, String escenario) {
        switch (escenario) {
            case "SUCCESS", "SPECIAL_ID" -> {
                http.codigo = 201;
                http.cuerpo = cuerpoRespuesta("VALIDO");
            }
            case "REJECTION" -> {
                http.codigo = 400;
                http.cuerpo = cuerpoRespuesta("RECHAZO");
            }
            case "EMPTY" -> {
                http.codigo = 201;
                http.cuerpo = "";
            }
            case "MALFORMED" -> {
                http.codigo = 201;
                http.cuerpo = "{no-json";
            }
            case "JSON_NULL" -> {
                http.codigo = 201;
                http.cuerpo = "null";
            }
            case "BAD_STATUS" -> {
                http.codigo = 500;
                http.cuerpo = cuerpoRespuesta("VALIDO");
            }
            case "NETWORK" -> http.falloRed = new IOException("conexión rechazada");
            case "INTERRUPTED" -> http.interrupcion = new InterruptedException("interrumpido");
            case "INVALID_URL" -> {
                http.codigo = 201;
                http.cuerpo = cuerpoRespuesta("VALIDO");
            }
            default -> throw new IllegalArgumentException(escenario);
        }
    }

    private static String cuerpoRespuesta(String tipo) {
        return switch (tipo) {
            case "VALIDO" -> "{\"correcto\":true,\"mensaje\":\"pendiente\","
                    + "\"idSolicitudCambio\":\"CAMBIO-1\"}";
            case "RECHAZO" -> "{\"correcto\":false,\"mensaje\":\"rechazado\","
                    + "\"idSolicitudCambio\":null}";
            case "VACIO" -> "";
            case "MALFORMADO" -> "{no-json";
            case "NULL" -> "null";
            default -> throw new IllegalArgumentException(tipo);
        };
    }
}
