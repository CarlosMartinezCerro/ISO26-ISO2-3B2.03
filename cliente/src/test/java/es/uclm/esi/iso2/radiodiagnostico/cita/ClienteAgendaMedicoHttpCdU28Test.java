package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas del cliente HTTP del CdU28 diseñadas en {@code docs/testing/CdU28-diseno-pruebas.md}
 * (unidades HA y HK). Se usa {@link HttpClientFalso}: no hay red.
 */
@DisplayName("CdU28 · Cliente HTTP de agendas")
class ClienteAgendaMedicoHttpCdU28Test {

    private static final LocalDate DIA = LocalDate.of(2027, 3, 16);
    private static final AgendaMedico AGENDA = new AgendaMedico("00000001R", DIA, LocalTime.of(9, 0),
            LocalTime.of(14, 0), "SALA-1");
    private static final String AGENDA_JSON = "{\"dniMedico\":\"00000001R\",\"fecha\":\"2027-03-16\","
            + "\"horaInicio\":\"09:00\",\"horaFin\":\"14:00\",\"sala\":\"SALA-1\"}";

    @Nested
    @DisplayName("HA · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0} · {1} {2} {3} {4} → {5}")
        @CsvSource({
                "HA-EU-01, P1, Q1, R1, U1, CORRECTO, RUTA",
                "HA-EU-02, P2, Q2, R2, U1, RECHAZO, RUTA",
                "HA-EU-03, P3, Q3, R3, U1, ARGUMENTO, -",
                "HA-EU-04, P1, Q4, R4, U1, ARGUMENTO, -",
                "HA-EU-05, P2, Q5, R5, U1, ARGUMENTO, -",
                "HA-EU-06, P3, Q1, R6, U1, INTERRUMPIDA, RUTA",
                "HA-EU-07, P1, Q2, R7, U2, COMUNICACION, -",
                "HA-EU-08, P2, Q1, R3, U1, COMUNICACION, RUTA",
                "HA-EU-09, P3, Q1, R4, U1, COMUNICACION, RUTA",
                "HA-EU-10, P1, Q1, R5, U1, COMUNICACION, RUTA",
                "HA-EU-11, P2, Q1, R7, U1, CORRECTO_CITA, RUTA",
        })
        @DisplayName("HA · each use (apartado 6.4)")
        void eachUse(String id, String operacion, String datos, String respuesta, String url, String resultado,
                     String peticion) {
            comprobar(id, operacion, datos, respuesta, url, resultado, peticion);
        }
    }

    @Nested
    @DisplayName("HA · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0} · {1} {2} {3} {4} → {5}")
        @CsvFileSource(resources = "/cdu28/ha-pairwise.csv", numLinesToSkip = 1, encoding = "UTF-8")
        @DisplayName("HA · pairwise (apartado 7.2, comprobado con PICT)")
        void pairwise(String id, String operacion, String datos, String respuesta, String url, String resultado,
                      String peticion) {
            comprobar(id, operacion, datos, respuesta, url, resultado, peticion);
        }
    }

    @Nested
    @DisplayName("HK · Each use (constructores)")
    class Constructores {

        @Test
        @DisplayName("HK-EU-01 · URL nula → NullPointerException")
        void urlNula() {
            assertThrows(NullPointerException.class, () -> new ClienteAgendaMedicoHttp(null));
        }

        @Test
        @DisplayName("HK-EU-02 · cliente HTTP nulo → NullPointerException")
        void httpNulo() {
            assertThrows(NullPointerException.class, () -> new ClienteAgendaMedicoHttp("http://localhost:7070", null));
        }

        @Test
        @DisplayName("HK-EU-03 · se quitan las barras finales de la URL")
        void barras() {
            HttpClientFalso http = new HttpClientFalso();
            http.cuerpo = "{\"correcto\":true,\"mensaje\":\"Ok\"}";
            new ClienteAgendaMedicoHttp("http://localhost:7070///", http).consultarAgenda("00000001R", DIA);
            assertEquals("http://localhost:7070/medicos/00000001R/agenda/2027-03-16",
                    http.peticiones.get(0).uri().toString());
        }

        @Test
        @DisplayName("HK-EU-04 · el constructor con solo la URL crea su propio cliente HTTP")
        void soloUrl() {
            ClienteAgendaMedicoHttp cliente = new ClienteAgendaMedicoHttp("localhost:7070");
            assertThrows(ErrorComunicacionException.class, () -> cliente.consultarAgenda("00000001R", DIA));
        }
    }

    private static void comprobar(String id, String operacion, String datos, String respuesta, String url,
                                  String resultado, String peticion) {
        HttpClientFalso http = new HttpClientFalso();
        preparar(http, respuesta);
        ClienteAgendaMedico cliente = new ClienteAgendaMedicoHttp(
                url.equals("U1") ? "http://localhost:7070/" : "localhost:7070", http);
        DatosAgendaMedico entrada = datos(datos);
        Llamada llamada = () -> switch (operacion) {
            case "P1" -> cliente.consultarAgenda(dni(entrada), fecha(entrada));
            case "P2" -> cliente.definirAgenda(entrada);
            default -> cliente.cerrarAgenda(dni(entrada), fecha(entrada));
        };

        switch (resultado) {
            case "CORRECTO" -> assertEquals(new ResultadoAgendaMedico(true, "Agenda guardada.", AGENDA, List.of()),
                    llamada.hacer(), id);
            case "CORRECTO_CITA" -> {
                ResultadoAgendaMedico r = llamada.hacer();
                assertEquals(AGENDA, r.agenda(), id);
                assertEquals(List.of(new CitaPaciente("CITA-1", "SOL-1", "FICTICIO-001", "Radiografía",
                        LocalDateTime.of(2027, 3, 16, 10, 0), "SALA-1", "ASIGNADA")), r.citas(), id);
            }
            case "RECHAZO" -> assertEquals(new ResultadoAgendaMedico(false, "Conflicto.", null, List.of()),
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
        String metodo = switch (operacion) {
            case "P1" -> "GET";
            case "P2" -> "PUT";
            default -> "DELETE";
        };
        assertEquals(metodo, http.peticiones.get(0).method(), id);
        assertEquals(datos.equals("Q2") ? "/medicos/0000%200001%2FR/agenda/2027-03-16"
                : "/medicos/00000001R/agenda/2027-03-16", http.peticiones.get(0).uri().getRawPath(), id);
        assertEquals(operacion.equals("P2") ? "{\"horaInicio\":\"09:00\",\"horaFin\":\"14:00\",\"sala\":\"SALA-1\"}"
                : "", http.cuerpos.get(0), id);
    }

    @FunctionalInterface
    private interface Llamada {
        ResultadoAgendaMedico hacer();
    }

    private static void preparar(HttpClientFalso http, String respuesta) {
        switch (respuesta) {
            case "R1" -> http.cuerpo = "{\"correcto\":true,\"mensaje\":\"Agenda guardada.\",\"agenda\":"
                    + AGENDA_JSON + ",\"citas\":[]}";
            case "R2" -> {
                http.codigo = 409;
                http.cuerpo = "{\"correcto\":false,\"mensaje\":\"Conflicto.\",\"agenda\":null,\"citas\":[]}";
            }
            case "R3" -> http.cuerpo = "null";
            case "R4" -> {
                http.codigo = 500;
                http.cuerpo = "<html>Internal server error</html>";
            }
            case "R5" -> http.falloRed = new IOException("Conexión rechazada");
            case "R6" -> http.interrupcion = new InterruptedException("Interrumpida");
            // Con campos que el cliente no conoce (motivoCambio, numReprogramaciones): se ignoran.
            case "R7" -> http.cuerpo = "{\"correcto\":true,\"mensaje\":\"Agenda guardada.\",\"agenda\":" + AGENDA_JSON
                    + ",\"citas\":[{\"id\":\"CITA-1\",\"idSolicitud\":\"SOL-1\",\"dniPaciente\":\"FICTICIO-001\","
                    + "\"tipoPrueba\":\"Radiografía\",\"fechaHora\":\"2027-03-16T10:00:00\",\"sala\":\"SALA-1\","
                    + "\"estado\":\"ASIGNADA\",\"motivoCambio\":null,\"numReprogramaciones\":0}]}";
            default -> throw new IllegalArgumentException(respuesta);
        }
    }

    private static DatosAgendaMedico datos(String q) {
        return switch (q) {
            case "Q1" -> new DatosAgendaMedico("00000001R", DIA, "09:00", "14:00", "SALA-1");
            case "Q2" -> new DatosAgendaMedico("0000 0001/R", DIA, "09:00", "14:00", "SALA-1");
            case "Q3" -> new DatosAgendaMedico(null, DIA, "09:00", "14:00", "SALA-1");
            case "Q4" -> new DatosAgendaMedico("00000001R", null, "09:00", "14:00", "SALA-1");
            case "Q5" -> null;
            default -> throw new IllegalArgumentException(q);
        };
    }

    private static String dni(DatosAgendaMedico datos) {
        return datos == null ? null : datos.dniMedico();
    }

    private static LocalDate fecha(DatosAgendaMedico datos) {
        return datos == null ? null : datos.fecha();
    }
}
