package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas del cliente HTTP del CdU27 diseñadas en {@code docs/testing/CdU27-diseno-pruebas.md}
 * (unidades HN y HK). Se usa {@link HttpClientFalso}: no hay red.
 */
@DisplayName("CdU27 · Cliente HTTP de cancelación de citas")
class ClienteCancelacionCitasHttpCdU27Test {

    private static final String MOTIVO = "Avería del equipo";

    @Nested
    @DisplayName("HN · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0} · {1} {2} {3} → {4}")
        @CsvSource({
                "HN-EU-01, Q1, H1, U1, CORRECTO, RUTA",
                "HN-EU-02, Q2, H2, U1, RECHAZO, RUTA",
                "HN-EU-03, Q3, H3, U1, COMUNICACION, RUTA",
                "HN-EU-04, Q4, H1, U1, ARGUMENTO, -",
                "HN-EU-05, Q5, H1, U1, ARGUMENTO, -",
                "HN-EU-06, Q1, H4, U1, COMUNICACION, RUTA",
                "HN-EU-07, Q1, H5, U1, COMUNICACION, RUTA",
                "HN-EU-08, Q1, H6, U1, INTERRUMPIDA, RUTA",
                "HN-EU-09, Q1, H1, U2, COMUNICACION, -",
        })
        @DisplayName("HN · each use (apartado 6.2)")
        void eachUse(String id, String datos, String respuesta, String url, String resultado, String peticion) {
            comprobar(id, datos, respuesta, url, resultado, peticion);
        }
    }

    @Nested
    @DisplayName("HN · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0} · {1} {2} {3} → {4}")
        @CsvFileSource(resources = "/cdu27/hn-pairwise.csv", numLinesToSkip = 1, encoding = "UTF-8")
        @DisplayName("HN · pairwise (apartado 7.3, comprobado con PICT)")
        void pairwise(String id, String datos, String respuesta, String url, String resultado, String peticion) {
            comprobar(id, datos, respuesta, url, resultado, peticion);
        }
    }

    @Nested
    @DisplayName("HK · Each use (constructores)")
    class Constructores {

        @Test
        @DisplayName("HK-EU-01 · sin URL se rechaza")
        void sinUrl() {
            assertThrows(NullPointerException.class, () -> new ClienteCancelacionCitasHttp(null, new HttpClientFalso()));
        }

        @Test
        @DisplayName("HK-EU-02 · sin cliente HTTP se rechaza")
        void sinClienteHttp() {
            assertThrows(NullPointerException.class, () -> new ClienteCancelacionCitasHttp("http://localhost:7070", null));
        }

        @Test
        @DisplayName("HK-EU-03 · el constructor con solo la URL crea su propio cliente HTTP")
        void soloUrl() {
            ClienteCancelacionCitas cliente = new ClienteCancelacionCitasHttp("localhost:7070");
            assertThrows(ErrorComunicacionException.class,
                    () -> cliente.cancelarCita(new DatosCancelacionCita("CITA-SOL-001", MOTIVO)));
        }
    }

    private static void comprobar(String id, String datos, String respuesta, String url,
                                  String resultado, String peticion) {
        HttpClientFalso http = new HttpClientFalso();
        preparar(http, respuesta);
        ClienteCancelacionCitas cliente = new ClienteCancelacionCitasHttp(
                url.equals("U1") ? "http://localhost:7070/" : "localhost:7070", http);
        DatosCancelacionCita entrada = datos(datos);

        switch (resultado) {
            case "CORRECTO" -> assertEquals(new ResultadoCancelacion(true, "Cita cancelada."),
                    cliente.cancelarCita(entrada), id);
            case "RECHAZO" -> assertEquals(new ResultadoCancelacion(false, "La cita ya está cancelada."),
                    cliente.cancelarCita(entrada), id);
            case "COMUNICACION" -> assertThrows(ErrorComunicacionException.class,
                    () -> cliente.cancelarCita(entrada), id);
            case "INTERRUMPIDA" -> {
                assertThrows(ErrorComunicacionException.class, () -> cliente.cancelarCita(entrada), id);
                assertTrue(Thread.interrupted(), id + ": se conserva la interrupción del hilo");
            }
            case "ARGUMENTO" -> assertThrows(IllegalArgumentException.class,
                    () -> cliente.cancelarCita(entrada), id);
            default -> fail(id + ": resultado esperado desconocido " + resultado);
        }

        if (peticion.equals("-")) {
            assertEquals(0, http.peticiones.size(), id + ": no se envía ninguna petición");
        } else {
            assertEquals(1, http.peticiones.size(), id);
            assertEquals("POST", http.peticiones.get(0).method(), id);
            assertEquals(datos.equals("Q2") ? "/citas/CITA%2F1%20A/cancelacion" : "/citas/CITA-SOL-001/cancelacion",
                    http.peticiones.get(0).uri().getRawPath(), id);
            assertEquals(datos.equals("Q3") ? "{\"motivo\":null}" : "{\"motivo\":\"" + MOTIVO + "\"}",
                    http.cuerpos.get(0), id);
        }
    }

    private static void preparar(HttpClientFalso http, String respuesta) {
        switch (respuesta) {
            case "H1" -> http.cuerpo = "{\"correcto\":true,\"mensaje\":\"Cita cancelada.\"}";
            case "H2" -> {
                http.codigo = 400;
                http.cuerpo = "{\"correcto\":false,\"mensaje\":\"La cita ya está cancelada.\"}";
            }
            case "H3" -> http.cuerpo = "null";
            case "H4" -> {
                http.codigo = 500;
                http.cuerpo = "<html>Internal server error</html>";
            }
            case "H5" -> http.falloRed = new IOException("Conexión rechazada");
            case "H6" -> http.interrupcion = new InterruptedException("Interrumpida");
            default -> throw new IllegalArgumentException(respuesta);
        }
    }

    private static DatosCancelacionCita datos(String q) {
        return switch (q) {
            case "Q1" -> new DatosCancelacionCita("CITA-SOL-001", MOTIVO);
            case "Q2" -> new DatosCancelacionCita("CITA/1 A", MOTIVO);
            case "Q3" -> new DatosCancelacionCita("CITA-SOL-001", null);
            case "Q4" -> null;
            case "Q5" -> new DatosCancelacionCita(null, MOTIVO);
            default -> throw new IllegalArgumentException(q);
        };
    }
}
