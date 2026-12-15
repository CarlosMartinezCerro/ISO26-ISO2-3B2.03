package es.uclm.esi.iso2.radiodiagnostico.incidencia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas del cliente HTTP del CdU8 diseñadas en {@code docs/testing/CdU8-diseno-pruebas.md}
 * (unidades HI y HK). Se usa {@link HttpClientFalso}: no hay red.
 */
@DisplayName("CdU8 · Cliente HTTP de incidencias")
class ClienteIncidenciasHttpCdU8Test {

    private static final Incidencia INCIDENCIA = new Incidencia("INC-1", "12345678Z", "CITA", "Texto", "CITA-1",
            LocalDateTime.of(2027, 3, 15, 10, 0), "ABIERTA");
    private static final String INCIDENCIA_JSON = "{\"id\":\"INC-1\",\"dniPaciente\":\"12345678Z\",\"tipo\":\"CITA\","
            + "\"descripcion\":\"Texto\",\"idCita\":\"CITA-1\",\"fechaHora\":\"2027-03-15T10:00:00\","
            + "\"estado\":\"ABIERTA\"}";

    @Nested
    @DisplayName("HI · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0} · {1} {2} {3} {4} → {5}")
        @CsvSource({
                "HI-EU-01, P1, Q1, R1, U1, CORRECTO, RUTA",
                "HI-EU-02, P2, Q2, R2, U1, RECHAZO, RUTA",
                "HI-EU-03, P1, Q3, R3, U1, COMUNICACION, RUTA",
                "HI-EU-04, P2, Q4, R4, U1, ARGUMENTO, -",
                "HI-EU-05, P1, Q5, R5, U1, ARGUMENTO, -",
                "HI-EU-06, P2, Q1, R6, U1, INTERRUMPIDA, RUTA",
                "HI-EU-07, P1, Q2, R7, U2, COMUNICACION, -",
                "HI-EU-08, P2, Q1, R4, U1, COMUNICACION, RUTA",
                "HI-EU-09, P1, Q1, R5, U1, COMUNICACION, RUTA",
                "HI-EU-10, P2, Q1, R7, U1, CORRECTO, RUTA",
        })
        @DisplayName("HI · each use (apartado 6.4)")
        void eachUse(String id, String p, String q, String r, String u, String resultado, String peticion) {
            comprobar(id, p, q, r, u, resultado, peticion);
        }
    }

    @Nested
    @DisplayName("HI · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0} · {1} {2} {3} {4} → {5}")
        @CsvFileSource(resources = "/cdu8/hi-pairwise.csv", numLinesToSkip = 1, encoding = "UTF-8")
        @DisplayName("HI · pairwise (apartado 7.2, comprobado con PICT)")
        void pairwise(String id, String p, String q, String r, String u, String resultado, String peticion) {
            comprobar(id, p, q, r, u, resultado, peticion);
        }
    }

    @Nested
    @DisplayName("HK · Each use (constructores)")
    class Constructores {

        @Test
        @DisplayName("HK-EU-01 · URL nula → NullPointerException")
        void urlNula() {
            assertThrows(NullPointerException.class, () -> new ClienteIncidenciasHttp(null));
        }

        @Test
        @DisplayName("HK-EU-02 · cliente HTTP nulo → NullPointerException")
        void httpNulo() {
            assertThrows(NullPointerException.class, () -> new ClienteIncidenciasHttp("http://localhost:7070", null));
        }

        @Test
        @DisplayName("HK-EU-03 · el constructor con solo la URL crea su propio cliente HTTP")
        void soloUrl() {
            ClienteIncidenciasHttp cliente = new ClienteIncidenciasHttp("localhost:7070");
            assertThrows(ErrorComunicacionException.class, () -> cliente.consultarIncidencias("12345678Z"));
        }
    }

    private static void comprobar(String id, String p, String q, String r, String u, String resultado,
                                  String peticion) {
        HttpClientFalso http = new HttpClientFalso();
        preparar(http, r);
        ClienteIncidencias cliente = new ClienteIncidenciasHttp(
                u.equals("U1") ? "http://localhost:7070/" : "localhost:7070", http);
        DatosIncidencia datos = datos(q);
        Llamada llamada = () -> p.equals("P1") ? cliente.comunicarIncidencia(datos)
                : cliente.consultarIncidencias(datos == null ? null : datos.dniPaciente());

        switch (resultado) {
            case "CORRECTO" -> assertEquals(new ResultadoIncidencias(true, "Hecho.", List.of(INCIDENCIA)),
                    llamada.hacer(), id);
            case "RECHAZO" -> assertEquals(new ResultadoIncidencias(false, "No existe el paciente.", List.of()),
                    llamada.hacer(), id);
            case "COMUNICACION" -> assertThrows(ErrorComunicacionException.class, llamada::hacer, id);
            case "INTERRUMPIDA" -> {
                assertThrows(ErrorComunicacionException.class, llamada::hacer, id);
                assertTrue(Thread.interrupted(), id + ": se conserva la interrupción del hilo");
            }
            case "ARGUMENTO" -> assertThrows(IllegalArgumentException.class, llamada::hacer, id);
            default -> fail(id + ": resultado esperado desconocido " + resultado);
        }

        if (peticion.equals("-")) {
            assertEquals(0, http.peticiones.size(), id + ": no se envía ninguna petición");
            return;
        }
        assertEquals(1, http.peticiones.size(), id);
        assertEquals(p.equals("P1") ? "POST" : "GET", http.peticiones.get(0).method(), id);
        assertEquals(q.equals("Q3") ? "/pacientes/1234%205678%2FZ/incidencias" : "/pacientes/12345678Z/incidencias",
                http.peticiones.get(0).uri().getRawPath(), id);
        String cuerpo = switch (q) {
            case "Q1" -> "{\"tipo\":\"CITA\",\"descripcion\":\"Texto\",\"idCita\":\"CITA-1\"}";
            default -> "{\"tipo\":\"OTRA\",\"descripcion\":\"Texto\"}"; // sin cita: no se envía idCita
        };
        assertEquals(p.equals("P1") ? cuerpo : "", http.cuerpos.get(0), id);
    }

    @FunctionalInterface
    private interface Llamada {
        ResultadoIncidencias hacer();
    }

    private static void preparar(HttpClientFalso http, String r) {
        switch (r) {
            case "R1" -> http.cuerpo = "{\"correcto\":true,\"mensaje\":\"Hecho.\",\"incidencias\":[" + INCIDENCIA_JSON + "]}";
            case "R2" -> {
                http.codigo = 404;
                http.cuerpo = "{\"correcto\":false,\"mensaje\":\"No existe el paciente.\",\"incidencias\":[]}";
            }
            case "R3" -> http.cuerpo = "null";
            case "R4" -> {
                http.codigo = 500;
                http.cuerpo = "<html>Internal server error</html>";
            }
            case "R5" -> http.falloRed = new IOException("Conexión rechazada");
            case "R6" -> http.interrupcion = new InterruptedException("Interrumpida");
            // Con un campo que el cliente no conoce: se ignora.
            case "R7" -> http.cuerpo = "{\"correcto\":true,\"mensaje\":\"Hecho.\",\"incidencias\":[" + INCIDENCIA_JSON
                    + "],\"version\":2}";
            default -> throw new IllegalArgumentException(r);
        }
    }

    private static DatosIncidencia datos(String q) {
        return switch (q) {
            case "Q1" -> new DatosIncidencia("12345678Z", "CITA", "Texto", "CITA-1");
            case "Q2" -> new DatosIncidencia("12345678Z", "OTRA", "Texto", " ");
            case "Q3" -> new DatosIncidencia("1234 5678/Z", "OTRA", "Texto", null);
            case "Q4" -> new DatosIncidencia(null, "OTRA", "Texto", null);
            case "Q5" -> null;
            default -> throw new IllegalArgumentException(q);
        };
    }
}
