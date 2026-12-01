package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU01 · ClienteCitasHttp")
class ClienteCitasHttpCdU01Test {

    private static final String CUERPO_CITA = """
            [{"id":"CITA-1","idSolicitud":"SOL-1","dniPaciente":"12345678Z",
              "tipoPrueba":"Radiografía","fechaHora":"2026-12-01T10:30:00",
              "sala":"SALA-1","estado":"ASIGNADA"}]
            """;

    @Nested
    @DisplayName("Pairwise")
    class Pairwise {
        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu01/ch-pairwise.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("CH-PW · estado, cuerpo y transporte")
        void combinaEstadoCuerpoYTransporte(
                String id, String tokenEstado, String tokenCuerpo, String transporte, String resultadoEsperado) {
            HttpClientFalsoCdU01 http = new HttpClientFalsoCdU01();
            configurar(http, tokenEstado, tokenCuerpo, transporte);
            ClienteCitasHttp cliente = new ClienteCitasHttp("http://localhost:7070/", http);

            if ("LISTA".equals(resultadoEsperado)) {
                List<CitaPaciente> citas = cliente.consultarCitas();
                assertEquals(1, citas.size());
                assertEquals("CITA-1", citas.get(0).id());
                assertEquals("Radiografía", citas.get(0).tipoPrueba());
                assertEquals(LocalDateTime.of(2026, 12, 1, 10, 30), citas.get(0).fechaHora());
            } else if ("VACIA".equals(resultadoEsperado)) {
                assertEquals(List.of(), cliente.consultarCitas());
            } else if ("NULL".equals(resultadoEsperado)) {
                assertNull(cliente.consultarCitas());
            } else {
                ErrorComunicacionException error = assertThrows(ErrorComunicacionException.class,
                        cliente::consultarCitas);
                if ("NO_AUTENTICADO".equals(resultadoEsperado)) {
                    assertEquals("El paciente no está autenticado.", error.getMessage());
                }
                if ("ERROR_HTTP".equals(resultadoEsperado)) {
                    assertTrue(error.getMessage().contains("500"));
                }
                if ("ERROR_RED".equals(resultadoEsperado)) {
                    assertTrue(error.getCause() instanceof IOException);
                }
                if ("ERROR_INTERRUPCION".equals(resultadoEsperado)) {
                    try {
                        assertTrue(error.getCause() instanceof InterruptedException);
                        assertTrue(Thread.currentThread().isInterrupted());
                    } finally {
                        Thread.interrupted();
                    }
                }
            }

            assertEquals("GET", http.peticion.method());
            assertEquals("/citas", http.peticion.uri().getPath());
        }

        private void configurar(HttpClientFalsoCdU01 http, String estado, String cuerpo, String transporte) {
            if ("HTTP".equals(transporte)) {
                http.codigo = Integer.parseInt(estado);
                http.cuerpo = switch (cuerpo) {
                    case "CITAS" -> CUERPO_CITA;
                    case "VACIA" -> "[]";
                    case "VACIO" -> "";
                    case "MALFORMADO" -> "{no-json";
                    default -> "null";
                };
            } else if ("IO".equals(transporte)) {
                http.falloRed = new IOException("fallo simulado");
            } else {
                http.interrupcion = new InterruptedException("interrupción simulada");
            }
        }
    }

    @Nested
    @DisplayName("Valores límite")
    class ValoresLimite {
        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu01/ch-valores-limite.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("CH-VL · estado anterior, aceptado y siguiente")
        void estadoHttpAlrededorDe200(String id, int estado, String resultadoEsperado) {
            HttpClientFalsoCdU01 http = new HttpClientFalsoCdU01();
            http.codigo = estado;
            http.cuerpo = "[]";
            ClienteCitasHttp cliente = new ClienteCitasHttp("http://localhost:7070", http);

            if ("LISTA".equals(resultadoEsperado)) {
                assertEquals(List.of(), cliente.consultarCitas());
            } else {
                ErrorComunicacionException error = assertThrows(ErrorComunicacionException.class,
                        cliente::consultarCitas);
                assertTrue(error.getMessage().contains(Integer.toString(estado)));
            }
        }
    }

    @Nested
    @DisplayName("Conjetura de errores")
    class ErrorGuessing {
        @Test
        @DisplayName("CH-CJ-02 · fecha-hora inválida genera ErrorComunicacionException")
        void rechazaFechaHoraNoInterpretable() {
            HttpClientFalsoCdU01 http = new HttpClientFalsoCdU01();
            http.codigo = 200;
            http.cuerpo = """
                    [{\"id\":\"CITA-1\",\"idSolicitud\":\"SOL-1\",\"dniPaciente\":\"12345678Z\",
                      \"tipoPrueba\":\"Radiografía\",\"fechaHora\":\"31/02/2026\",
                      \"sala\":\"SALA-1\",\"estado\":\"ASIGNADA\"}]
                    """;

            assertThrows(ErrorComunicacionException.class,
                    () -> new ClienteCitasHttp("http://localhost:7070", http).consultarCitas());
        }
    }

    @Nested
    @DisplayName("Constructor")
    class Constructor {
        @Test
        @DisplayName("CU-EU-01 · acepta URL y cliente HTTP")
        void aceptaDependenciasValidas() {
            new ClienteCitasHttp("http://localhost:7070", new HttpClientFalsoCdU01());
        }

        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu01/cu-error-guessing.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("CU-CJ · rechaza dependencias nulas")
        void rechazaDependenciaNula(String id, String dependenciaNula) {
            assertThrows(NullPointerException.class, () -> {
                if ("URL".equals(dependenciaNula)) {
                    new ClienteCitasHttp(null, new HttpClientFalsoCdU01());
                } else {
                    new ClienteCitasHttp("http://localhost:7070", null);
                }
            });
        }
    }
}
