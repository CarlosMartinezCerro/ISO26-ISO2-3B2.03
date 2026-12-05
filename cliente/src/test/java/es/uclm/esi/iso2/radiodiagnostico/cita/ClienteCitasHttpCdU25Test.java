package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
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
 * CdU25, unidades HP, HA y HU (lo que el CdU25 usa de ClienteCitasHttp).
 * Diseño: docs/testing/CdU25-diseno-pruebas.md. El servidor es un HttpServer falso del JDK.
 */
@DisplayName("CdU25 · ClienteCitasHttp")
class ClienteCitasHttpCdU25Test {

    private static final String DOS_SOLICITUDES = "[{\"id\":\"SOL-002\",\"dniPaciente\":\"01234567L\","
            + "\"tipoPrueba\":\"TAC\",\"prioridad\":\"URGENTE\"},{\"id\":\"SOL-001\",\"dniPaciente\":\"12345678Z\","
            + "\"tipoPrueba\":\"Radiografía\",\"prioridad\":\"ORDINARIO\"}]";
    private static final List<SolicitudPendiente> SOLICITUDES = List.of(
            new SolicitudPendiente("SOL-002", "01234567L", "TAC", "URGENTE"),
            new SolicitudPendiente("SOL-001", "12345678Z", "Radiografía", "ORDINARIO"));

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

    /** Prepara la respuesta del servidor según el código H. */
    private void responder(String h) {
        switch (h) {
            case "OK_LISTA" -> { codigo = 200; cuerpo = DOS_SOLICITUDES; }
            case "OK_VACIA" -> { codigo = 200; cuerpo = "[]"; }
            case "OK_CAMPO_EXTRA" -> { codigo = 200; cuerpo = DOS_SOLICITUDES.replace("\"URGENTE\"}", "\"URGENTE\",\"estado\":\"PENDIENTE\"}"); }
            case "ASIGNADA" -> { codigo = 201; cuerpo = "{\"correcto\":true,\"mensaje\":\"Cita asignada.\"}"; }
            case "RECHAZO" -> { codigo = 400; cuerpo = "{\"correcto\":false,\"mensaje\":\"La sala ya está ocupada.\"}"; }
            case "NO_JSON" -> { codigo = 500; cuerpo = "Server Error"; }
            case "NULL" -> { codigo = 200; cuerpo = "null"; }
            case "VACIO" -> { codigo = 200; cuerpo = ""; }
            case "APAGADO" -> { codigo = 200; cuerpo = "[]"; servidor.stop(0); }
            default -> throw new IllegalArgumentException(h);
        }
    }

    @Nested
    @DisplayName("HP · Each use: obtener las solicitudes pendientes")
    class ObtenerPendientes {

        @ParameterizedTest(name = "{0}")
        @DisplayName("HP-EU-01 a HP-EU-03: respuestas correctas")
        @CsvSource(delimiter = '|', value = {
                "HP-EU-01 | H1 | OK_LISTA | 2",
                "HP-EU-02 | H2 | OK_VACIA | 0",
                "HP-EU-03 | H3 | OK_CAMPO_EXTRA | 2"})
        void respuestasCorrectas(String id, String codigoH, String respuesta, int filas) {
            responder(respuesta);

            List<SolicitudPendiente> solicitudes = new ClienteCitasHttp(url()).obtenerSolicitudesPendientes();

            assertEquals("GET", metodoRecibido, id);
            assertEquals("/solicitudes/pendientes", rutaRecibida, id);
            assertEquals(filas == 0 ? List.of() : SOLICITUDES, solicitudes, id);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("HP-EU-04 a HP-EU-07: fallos de comunicación")
        @CsvSource(delimiter = '|', value = {
                "HP-EU-04 | H4 | NO_JSON",
                "HP-EU-05 (PF-5) | H5 | NULL",
                "HP-EU-06 (PF-5) | H6 | VACIO",
                "HP-EU-07 | H7 | APAGADO"})
        void fallosDeComunicacion(String id, String codigoH, String respuesta) {
            responder(respuesta);
            ClienteCitasHttp cliente = new ClienteCitasHttp(url());
            assertThrows(ErrorComunicacionException.class, cliente::obtenerSolicitudesPendientes, id);
        }

        @Test
        @DisplayName("HP-EU-08: hilo interrumpido; se conserva la interrupción")
        void hiloInterrumpido() {
            responder("OK_LISTA");
            ClienteCitasHttp cliente = new ClienteCitasHttp(url());
            Thread.currentThread().interrupt();
            try {
                assertThrows(ErrorComunicacionException.class, cliente::obtenerSolicitudesPendientes);
                assertTrue(Thread.currentThread().isInterrupted());
            } finally {
                Thread.interrupted();
            }
        }
    }

    @Nested
    @DisplayName("HA · Pairwise (= producto cartesiano): asignar cita")
    class Asignar {

        @ParameterizedTest(name = "{0}")
        @DisplayName("HA-PW-01 a HA-PW-15")
        @CsvSource(delimiter = '|', value = {
                "HA-PW-01 | Y1 H1 | ASIGNADA",
                "HA-PW-02 | Y1 H2 | RECHAZO",
                "HA-PW-03 | Y1 H3 | NO_JSON",
                "HA-PW-04 (PF-5) | Y1 H4 | NULL",
                "HA-PW-05 | Y1 H5 | APAGADO",
                "HA-PW-06 | Y2 H1 | ASIGNADA",
                "HA-PW-07 | Y2 H2 | RECHAZO",
                "HA-PW-08 | Y2 H3 | NO_JSON",
                "HA-PW-09 (PF-5) | Y2 H4 | NULL",
                "HA-PW-10 | Y2 H5 | APAGADO",
                "HA-PW-11 | Y3 H1 | ASIGNADA",
                "HA-PW-12 | Y3 H2 | RECHAZO",
                "HA-PW-13 | Y3 H3 | NO_JSON",
                "HA-PW-14 (PF-5) | Y3 H4 | NULL",
                "HA-PW-15 | Y3 H5 | APAGADO"})
        void asignarCita(String id, String entradas, String respuesta) throws IOException {
            DatosAsignacionCita datos = switch (entradas.split(" ")[0]) {
                case "Y1" -> new DatosAsignacionCita("SOL-001", LocalDateTime.of(2026, 12, 3, 9, 30), "SALA-RX-1");
                case "Y2" -> new DatosAsignacionCita("SOL-001", LocalDateTime.of(2026, 12, 3, 9, 30), "Sala ñ 1");
                default -> new DatosAsignacionCita("SOL-001",
                        LocalDateTime.of(2026, 12, 3, 9, 30, 15, 500_000_000), "SALA-RX-1");
            };
            responder(respuesta);
            ClienteCitasHttp cliente = new ClienteCitasHttp(url());

            switch (respuesta) {
                case "ASIGNADA" -> assertEquals(new ResultadoAsignacion(true, "Cita asignada."),
                        cliente.asignarCita(datos), id);
                case "RECHAZO" -> assertEquals(new ResultadoAsignacion(false, "La sala ya está ocupada."),
                        cliente.asignarCita(datos), id);
                default -> assertThrows(ErrorComunicacionException.class, () -> cliente.asignarCita(datos), id);
            }
            if (!respuesta.equals("APAGADO")) {
                // Lo que llega al servidor son los mismos datos, en JSON y en UTF-8.
                assertEquals("POST", metodoRecibido, id);
                assertEquals("/citas", rutaRecibida, id);
                ObjectMapper json = new ObjectMapper().registerModule(new JavaTimeModule());
                assertEquals(datos, json.readValue(cuerpoRecibido, DatosAsignacionCita.class), id);
            }
        }
    }

    @Nested
    @DisplayName("HU · Pairwise (= producto cartesiano): constructores")
    class Constructores {

        @ParameterizedTest(name = "{0}")
        @DisplayName("HU-PW-01 a HU-PW-08")
        @CsvSource(delimiter = '|', value = {
                "HU-PW-01 | U1 W1 | OK",
                "HU-PW-02 | U2 W1 | OK",
                "HU-PW-03 | U3 W1 | NPE",
                "HU-PW-04 (PF-6) | U4 W1 | ERROR_COMUNICACION",
                "HU-PW-05 | U1 W2 | NPE",
                "HU-PW-06 | U2 W2 | NPE",
                "HU-PW-07 | U3 W2 | NPE",
                "HU-PW-08 | U4 W2 | NPE"})
        void constructores(String id, String entradas, String esperado) {
            String[] v = entradas.split(" ");
            String puerto = "localhost:" + servidor.getAddress().getPort();
            String urlServidor = switch (v[0]) {
                case "U1" -> "http://" + puerto;
                case "U2" -> "http://" + puerto + "/";
                case "U3" -> null;
                default -> puerto;
            };
            HttpClient http = v[1].equals("W1") ? HttpClient.newHttpClient() : null;
            responder("OK_VACIA");

            switch (esperado) {
                case "NPE" -> assertThrows(NullPointerException.class, () -> new ClienteCitasHttp(urlServidor, http), id);
                case "ERROR_COMUNICACION" -> {
                    ClienteCitasHttp cliente = new ClienteCitasHttp(urlServidor, http);
                    assertThrows(ErrorComunicacionException.class, cliente::obtenerSolicitudesPendientes, id);
                    assertThrows(ErrorComunicacionException.class, () -> cliente.asignarCita(
                            new DatosAsignacionCita("SOL-001", LocalDateTime.of(2026, 12, 3, 9, 30), "SALA-RX-1")), id);
                }
                default -> {
                    assertEquals(List.of(), new ClienteCitasHttp(urlServidor, http).obtenerSolicitudesPendientes(), id);
                    assertEquals("/solicitudes/pendientes", rutaRecibida, id + ": sin barras repetidas");
                }
            }
        }
    }
}
