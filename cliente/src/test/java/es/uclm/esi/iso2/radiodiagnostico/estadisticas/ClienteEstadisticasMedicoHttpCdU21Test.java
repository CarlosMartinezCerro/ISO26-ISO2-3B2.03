package es.uclm.esi.iso2.radiodiagnostico.estadisticas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU21, unidades HE ({@code consultar}), HR ({@code ruta}) y HU (constructores) de
 * {@link ClienteEstadisticasMedicoHttp}. El servidor es un HttpServer falso del JDK.
 * Diseño: docs/testing/CdU21-diseno-pruebas.md.
 */
@DisplayName("CdU21 · ClienteEstadisticasMedicoHttp")
class ClienteEstadisticasMedicoHttpCdU21Test {

    static final String OK = "{\"correcto\":true,\"mensaje\":\"Estadísticas de sus solicitudes.\",\"estadisticas\":{"
            + "\"dniMedico\":\"00000001R\",\"desde\":\"2026-11-08\",\"hasta\":\"2026-12-08\",\"solicitudes\":5,"
            + "\"pendientes\":1,\"citadas\":3,\"canceladas\":1,\"citasConEspera\":3,\"esperaMediaDias\":8.7,"
            + "\"esperaMinimaDias\":1,\"esperaMaximaDias\":15,\"citasPorTipoPrueba\":{\"TAC\":2,\"Resonancia\":1},"
            + "\"citasPorSala\":{\"Sala 2\":2,\"Sala 1\":1},\"citasRealizadas\":1,\"repeticionesVencidas\":3,"
            + "\"repeticionesCitadas\":2,\"adherenciaPorcentaje\":66.7}}";

    private HttpServer servidor;
    private String rutaRecibida;
    private String metodoRecibido;
    private int codigo;
    private String cuerpo;

    @BeforeEach
    void arrancarServidorFalso() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        servidor.createContext("/", intercambio -> {
            rutaRecibida = intercambio.getRequestURI().getRawPath()
                    + (intercambio.getRequestURI().getRawQuery() == null ? "" : "?" + intercambio.getRequestURI().getRawQuery());
            metodoRecibido = intercambio.getRequestMethod();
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

        @Test
        @DisplayName("HE-EU-01 = HE-DC-01: 200 con estadísticas")
        void conEstadisticas() {
            codigo = 200;
            cuerpo = OK;
            ResultadoEstadisticasMedico r = new ClienteEstadisticasMedicoHttp(url())
                    .consultar("00000001R", LocalDate.of(2026, 11, 8), null);
            assertTrue(r.correcto());
            EstadisticasSolicitudesMedico e = r.estadisticas();
            assertEquals("2026-11-08", e.desde());
            assertEquals(5, e.solicitudes());
            assertEquals(8.7, e.esperaMediaDias());
            assertEquals(Map.of("TAC", 2, "Resonancia", 1), e.citasPorTipoPrueba());
            assertEquals(66.7, e.adherenciaPorcentaje());
            assertEquals("GET", metodoRecibido);
            assertEquals("/medicos/00000001R/estadisticas?desde=2026-11-08", rutaRecibida);
        }

        @Test
        @DisplayName("HE-EU-02: 400 con el motivo")
        void rechazo() {
            codigo = 400;
            cuerpo = "{\"correcto\":false,\"mensaje\":\"El usuario 12345678Z no es un médico.\",\"estadisticas\":null}";
            ResultadoEstadisticasMedico r = new ClienteEstadisticasMedicoHttp(url()).consultar("12345678Z", null, null);
            assertEquals(new ResultadoEstadisticasMedico(false, "El usuario 12345678Z no es un médico.", null), r);
        }

        @Test
        @DisplayName("HE-EU-03: estadísticas sin nulos opcionales ni mapas")
        void minimas() {
            codigo = 200;
            cuerpo = "{\"correcto\":true,\"mensaje\":\"No tiene solicitudes en el periodo elegido.\",\"estadisticas\":"
                    + "{\"dniMedico\":\"00000001R\",\"hasta\":\"2026-12-08\",\"solicitudes\":0,\"extra\":1}}";
            EstadisticasSolicitudesMedico e = new ClienteEstadisticasMedicoHttp(url())
                    .consultar("00000001R", null, null).estadisticas();
            assertNull(e.desde());
            assertNull(e.esperaMediaDias());
            assertEquals(Map.of(), e.citasPorSala());
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("HE-EU-04 a HE-EU-09: respuestas no válidas → ErrorComunicacionException")
        @CsvSource(delimiter = '|', value = {
                "HE-EU-04 = HE-DC-02 | 200 | null",
                "HE-EU-05 | 200 | ''",
                "HE-EU-06 | 500 | <html>Server Error</html>",
                "HE-EU-07 | 200 | {}",
                "HE-EU-08 | 200 | {\"correcto\":true,\"mensaje\":\"Estadísticas\"}",
                "HE-EU-09 | 400 | {\"correcto\":false,\"mensaje\":\"  \"}"})
        void noValidas(String id, int codigoHttp, String json) {
            codigo = codigoHttp;
            cuerpo = json;
            ClienteEstadisticasMedicoHttp cliente = new ClienteEstadisticasMedicoHttp(url());
            assertThrows(ErrorComunicacionException.class, () -> cliente.consultar("00000001R", null, null), id);
        }
    }

    @Nested
    @DisplayName("HR · Ruta")
    class Rutas {

        @ParameterizedTest(name = "{0}")
        @DisplayName("HR-EU-01 a HR-EU-05")
        @CsvSource(delimiter = '|', nullValues = "NULL", value = {
                "HR-EU-01 | 00000001R | NULL | NULL | /medicos/00000001R/estadisticas",
                "HR-EU-02 | 00000001R | 2026-11-08 | NULL | /medicos/00000001R/estadisticas?desde=2026-11-08",
                "HR-EU-03 | 00000001R | NULL | 2026-11-28 | /medicos/00000001R/estadisticas?hasta=2026-11-28",
                "HR-EU-04 | 00000001R | 2026-11-08 | 2026-11-28 | /medicos/00000001R/estadisticas?desde=2026-11-08&hasta=2026-11-28",
                "HR-CJ-01 | 'A B/1' | NULL | NULL | /medicos/A%20B%2F1/estadisticas"})
        void ruta(String id, String dni, LocalDate desde, LocalDate hasta, String esperada) {
            assertEquals(esperada, ClienteEstadisticasMedicoHttp.ruta(dni, desde, hasta), id);
        }
    }

    @Nested
    @DisplayName("HE · Fallos y constructores")
    class Fallos {

        @Test
        @DisplayName("HE-EU-10: sin DNI → IllegalArgumentException")
        void sinDni() {
            assertThrows(IllegalArgumentException.class,
                    () -> new ClienteEstadisticasMedicoHttp(url()).consultar(null, null, null));
        }

        @Test
        @DisplayName("HE-EU-11 = HE-DC-03: servidor parado")
        void servidorParado() {
            String direccion = url();
            servidor.stop(0);
            ErrorComunicacionException e = assertThrows(ErrorComunicacionException.class,
                    () -> new ClienteEstadisticasMedicoHttp(direccion).consultar("00000001R", null, null));
            assertInstanceOf(IOException.class, e.getCause());
        }

        @Test
        @DisplayName("HE-EU-12: dirección que no es una URL")
        void urlNoValida() {
            assertThrows(ErrorComunicacionException.class,
                    () -> new ClienteEstadisticasMedicoHttp("localhost:7070").consultar("00000001R", null, null));
        }

        @Test
        @DisplayName("HE-EU-13: hilo interrumpido")
        void interrumpido() {
            codigo = 200;
            cuerpo = OK;
            Thread.currentThread().interrupt();
            try {
                assertThrows(ErrorComunicacionException.class,
                        () -> new ClienteEstadisticasMedicoHttp(url()).consultar("00000001R", null, null));
                assertTrue(Thread.interrupted(), "se conserva la marca de interrupción");
            } finally {
                Thread.interrupted();
            }
        }

        @Test
        @DisplayName("HE-CJ-01: barras al final de la URL")
        void barras() {
            codigo = 200;
            cuerpo = OK;
            new ClienteEstadisticasMedicoHttp(url() + "///").consultar("00000001R", null, null);
            assertEquals("/medicos/00000001R/estadisticas", rutaRecibida);
        }

        @Test
        @DisplayName("HU-EU-01 a HU-EU-03: constructores")
        void constructores() {
            assertThrows(NullPointerException.class, () -> new ClienteEstadisticasMedicoHttp(null));
            assertThrows(NullPointerException.class, () -> new ClienteEstadisticasMedicoHttp("http://x", null));
            codigo = 200;
            cuerpo = OK;
            assertTrue(new ClienteEstadisticasMedicoHttp(url(), HttpClient.newHttpClient())
                    .consultar("00000001R", null, null).correcto());
        }
    }
}
