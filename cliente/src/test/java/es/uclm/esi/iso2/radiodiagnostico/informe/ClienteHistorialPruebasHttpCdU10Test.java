package es.uclm.esi.iso2.radiodiagnostico.informe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.http.HttpRequest;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas de {@link ClienteHistorialPruebasHttp} (unidades HC y HK de
 * {@code docs/testing/CdU10-diseno-pruebas.md}, apartado 7.5), con un {@link HttpClientFalso}.
 */
@DisplayName("CdU10 · Cliente HTTP del historial (diseño de pruebas)")
class ClienteHistorialPruebasHttpCdU10Test {

    private static final String URL = "http://localhost:7070";

    private static final String H1 = """
            {"correcto":true,"mensaje":"Se han encontrado 2 pruebas históricas.",
             "pruebas":[
               {"idPrueba":"IMG-001","dniPaciente":"12345678Z","tipoPrueba":"TAC","estado":"REALIZADA",
                "idInforme":"INF-10","referenciaPacs":"PACS-1","fecha":"2026-05-10T10:00:00"},
               {"idPrueba":"SOL-001","dniPaciente":"12345678Z","tipoPrueba":"Resonancia magnética",
                "estado":"PENDIENTE","idInforme":"-","referenciaPacs":"-","fecha":null,
                "campoNuevo":"se ignora"}]}
            """;
    private static final String H2 = """
            {"correcto":true,
             "mensaje":"El paciente 12345678Z no tiene pruebas históricas registradas.","pruebas":[]}
            """;
    private static final String H3 = """
            {"correcto":false,"mensaje":"El DNI del paciente es obligatorio.","pruebas":[]}
            """;

    private final HttpClientFalso http = new HttpClientFalso();

    @AfterEach
    void limpiarInterrupcion() {
        Thread.interrupted();
    }
    @Nested
    @DisplayName("HK · Each use")
    class EachUse {

        @Test
        @DisplayName("HK-EU-01 a 03 · URL y cliente HTTP obligatorios; la barra final de la URL se quita")
        void constructor() {
            responder(200, H2);
            new ClienteHistorialPruebasHttp(URL + "//", http).consultarPruebasHistoricas("12345678Z");
            assertEquals("/historial", http.peticiones.get(0).uri().getPath());

            assertThrows(NullPointerException.class, () -> new ClienteHistorialPruebasHttp(null, http));
            assertThrows(NullPointerException.class, () -> new ClienteHistorialPruebasHttp(URL, null));
        }
    }

    @Nested
    @DisplayName("HC · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0} · {1} {2}")
        @CsvSource({
            "HC-PW-01, Q1, H1",  "HC-PW-02, Q1, H2",  "HC-PW-03, Q1, H3",  "HC-PW-04, Q1, H4",
            "HC-PW-05, Q1, H5",  "HC-PW-06, Q1, H6",  "HC-PW-07, Q1, H7",  "HC-PW-08, Q1, H8",
            "HC-PW-09, Q1, H9",  "HC-PW-10, Q1, H10", "HC-PW-11, Q1, H11", "HC-PW-12, Q1, H12",
            "HC-PW-13, Q2, H1",  "HC-PW-14, Q2, H2",  "HC-PW-15, Q2, H3",  "HC-PW-16, Q2, H4",
            "HC-PW-17, Q2, H5",  "HC-PW-18, Q2, H6",  "HC-PW-19, Q2, H7",  "HC-PW-20, Q2, H8",
            "HC-PW-21, Q2, H9",  "HC-PW-22, Q2, H10", "HC-PW-23, Q2, H11", "HC-PW-24, Q2, H12",
            "HC-PW-25, Q3, H1",  "HC-PW-26, Q3, H2",  "HC-PW-27, Q3, H3",  "HC-PW-28, Q3, H4",
            "HC-PW-29, Q3, H5",  "HC-PW-30, Q3, H6",  "HC-PW-31, Q3, H7",  "HC-PW-32, Q3, H8",
            "HC-PW-33, Q3, H9",  "HC-PW-34, Q3, H10", "HC-PW-35, Q3, H11", "HC-PW-36, Q3, H12"
        })
        @DisplayName("HC · pairwise del DNI y la respuesta del servidor")
        void pairwise(String id, String q, String h) {
            prepararRespuesta(h);
            ClienteHistorialPruebasHttp cliente = new ClienteHistorialPruebasHttp(URL, http);

            switch (h) {
                case "H1" -> {
                    ResultadoHistorialPruebas r = cliente.consultarPruebasHistoricas(dni(q));
                    assertTrue(r.correcto());
                    assertEquals("Se han encontrado 2 pruebas históricas.", r.mensaje());
                    assertEquals(List.of(
                            new PruebaHistorica("IMG-001", "12345678Z", "TAC", "REALIZADA", "INF-10", "PACS-1",
                                    LocalDateTime.of(2026, 5, 10, 10, 0)),
                            new PruebaHistorica("SOL-001", "12345678Z", "Resonancia magnética", "PENDIENTE",
                                    "-", "-", null)), r.pruebas());
                }
                case "H2" -> {
                    ResultadoHistorialPruebas r = cliente.consultarPruebasHistoricas(dni(q));
                    assertTrue(r.correcto());
                    assertEquals(List.of(), r.pruebas());
                }
                case "H3" -> {
                    ResultadoHistorialPruebas r = cliente.consultarPruebasHistoricas(dni(q));
                    assertFalse(r.correcto());
                    assertEquals("El DNI del paciente es obligatorio.", r.mensaje());
                }
                default -> {
                    assertThrows(ErrorComunicacionException.class, () -> cliente.consultarPruebasHistoricas(dni(q)));
                    assertEquals("H12".equals(h), Thread.currentThread().isInterrupted(),
                            "solo H12 deja el hilo interrumpido");
                }
            }
            comprobarPeticion(q);
        }
    }

    @Nested
    @DisplayName("HC · Conjetura de errores")
    class ConjeturaDeErrores {

        @Test
        @DisplayName("HC-CJ-01 · Una URL sin http:// es un error de comunicación y no se envía nada")
        void urlSinEsquema() {
            ClienteHistorialPruebasHttp cliente = new ClienteHistorialPruebasHttp("localhost:7070", http);

            assertThrows(ErrorComunicacionException.class, () -> cliente.consultarPruebasHistoricas("12345678Z"));
            assertTrue(http.peticiones.isEmpty());
        }
    }

    /** Una sola petición GET a /historial con la consulta del código Q y Accept JSON. */
    private void comprobarPeticion(String q) {
        assertEquals(1, http.peticiones.size());
        HttpRequest peticion = http.peticiones.get(0);
        assertEquals("GET", peticion.method());
        assertEquals("/historial", peticion.uri().getPath());
        assertEquals(consulta(q), peticion.uri().getRawQuery());
        assertEquals(List.of("application/json"), peticion.headers().allValues("Accept"));
    }

    private void prepararRespuesta(String h) {
        switch (h) {
            case "H1" -> responder(200, H1);
            case "H2" -> responder(200, H2);
            case "H3" -> responder(400, H3);
            case "H4" -> responder(199, H2);
            case "H5" -> responder(201, H2);
            case "H6" -> responder(399, H3);
            case "H7" -> responder(401, H3);
            case "H8" -> responder(500, "Error interno");
            case "H9" -> responder(200, "null");
            case "H10" -> responder(200, "<html>Página no encontrada</html>");
            case "H11" -> http.falloRed = new IOException("Conexión rechazada");
            case "H12" -> http.interrupcion = new InterruptedException("Cancelada");
            default -> throw new IllegalArgumentException(h);
        }
    }

    private void responder(int codigo, String cuerpo) {
        http.codigo = codigo;
        http.cuerpo = cuerpo;
    }

    private static String dni(String q) {
        return switch (q) {
            case "Q1" -> "12345678Z";
            case "Q2" -> null;
            case "Q3" -> "12 34&x";
            default -> throw new IllegalArgumentException(q);
        };
    }

    private static String consulta(String q) {
        return switch (q) {
            case "Q1" -> "dniPaciente=12345678Z";
            case "Q2" -> "dniPaciente=";
            case "Q3" -> "dniPaciente=12+34%26x";
            default -> throw new IllegalArgumentException(q);
        };
    }
}
