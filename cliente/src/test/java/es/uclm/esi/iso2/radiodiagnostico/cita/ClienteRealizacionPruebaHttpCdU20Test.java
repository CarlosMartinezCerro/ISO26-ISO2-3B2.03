package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU20 · ClienteRealizacionPruebaHttp")
class ClienteRealizacionPruebaHttpCdU20Test {
    private static final String CITA = "{\"id\":\"cita-1\",\"idSolicitud\":\"sol-1\","
            + "\"dniPaciente\":\"12345678A\",\"tipoPrueba\":\"RM\","
            + "\"fechaHora\":\"2026-11-30T10:00:00\",\"sala\":\"Sala 1\","
            + "\"estado\":\"ASIGNADA\"}";

    @Nested
    @DisplayName("Pruebas unitarias con HttpClientFalsoCdU20")
    class Unitarias {
        private HttpClientFalsoCdU20 http;
        private ClienteRealizacionPrueba cliente;

        @BeforeEach
        void setUp() {
            http = new HttpClientFalsoCdU20();
            cliente = new ClienteRealizacionPruebaHttp("http://localhost:7070///", http);
        }

        @AfterEach
        void limpiarInterrupcion() {
            Thread.interrupted();
        }

        @Nested
        @DisplayName("Each use")
        class EachUse {
            @ParameterizedTest(name = "{0}")
            @CsvFileSource(resources = "/cdu20/cliente-http-each-use.csv", numLinesToSkip = 1, delimiter = ';')
            @DisplayName("CH-EU · envía GET/POST y procesa la respuesta correcta")
            void eachUse(String id, String operacion, int codigo, String tokenBody, String tokenIncidencias) {
                http.codigo = codigo;
                http.cuerpo = body(tokenBody);

                CitaPaciente resultado = invocar(cliente, operacion, tokenIncidencias);

                assertEquals("cita-1", resultado.id());
                assertEquals(operacion.equals("GET") ? "ASIGNADA" : "REALIZADA", resultado.estado());
                assertEquals(LocalDateTime.of(2026, 11, 30, 10, 0), resultado.fechaHora());
                var request = http.peticiones.getFirst();
                assertEquals(operacion, request.method());
                assertEquals(URI.create("http://localhost:7070/citas/cita-1"
                        + (operacion.equals("POST") ? "/realizacion" : "")), request.uri());
                assertEquals("application/json", request.headers().firstValue("Accept").orElseThrow());
                if (operacion.equals("POST")) {
                    assertEquals("application/json", request.headers().firstValue("Content-Type").orElseThrow());
                    assertEquals(tokenIncidencias.equals("DTO_NULO")
                                    ? "{\"incidencias\":null}" : "{\"incidencias\":\"Retraso\"}",
                            http.cuerpos.getFirst());
                } else {
                    assertEquals("", http.cuerpos.getFirst());
                }
            }
        }

        @Nested
        @DisplayName("Pairwise")
        class Pairwise {
            @ParameterizedTest(name = "{0}")
            @CsvFileSource(resources = "/cdu20/cliente-http-pairwise.csv", numLinesToSkip = 1, delimiter = ';')
            @DisplayName("CH-PW · operación, status y cuerpo")
            void combinaFactores(String id, String operacion, String tokenStatus,
                                 String tokenBody, String resultadoEsperado) {
                http.codigo = codigo(operacion, tokenStatus);
                http.cuerpo = body(tokenBody);

                if (resultadoEsperado.equals("CITA")) {
                    assertEquals("cita-1", invocar(cliente, operacion, "DTO_NULO").id());
                } else {
                    assertThrows(ErrorComunicacionException.class,
                            () -> invocar(cliente, operacion, "DTO_NULO"));
                }
                assertEquals(operacion, http.peticiones.getFirst().method());
            }
        }

        @Nested
        @DisplayName("Valores límite ligeros")
        class ValoresLimite {
            @ParameterizedTest(name = "{0}")
            @CsvFileSource(resources = "/cdu20/cliente-http-limites.csv", numLinesToSkip = 1, delimiter = ';')
            @DisplayName("CH-LIM · códigos inmediatamente adyacentes al éxito")
            void statusAdyacente(String id, String operacion, int codigo) {
                http.codigo = codigo;
                http.cuerpo = CITA;

                assertThrows(ErrorComunicacionException.class,
                        () -> invocar(cliente, operacion, "DTO_NULO"));
                assertEquals(codigo, http.codigo);
            }
        }

        @Nested
        @DisplayName("Conjetura de errores")
        class ErrorGuessing {
            @ParameterizedTest(name = "{0}")
            @CsvFileSource(resources = "/cdu20/cliente-http-error-guessing.csv", numLinesToSkip = 1, delimiter = ';')
            @DisplayName("CH-CJ · rechaza HTTP o cuerpos de respuesta incorrectos")
            void respuestaIncorrecta(String id, String operacion, int codigo,
                                     String tokenBody, String resultado) {
                http.codigo = codigo;
                http.cuerpo = body(tokenBody);

                ErrorComunicacionException error = assertThrows(ErrorComunicacionException.class,
                        () -> invocar(cliente, operacion, "DTO_NULO"));

                if (resultado.equals("ERROR_SERVIDOR")) {
                    assertEquals("No existe la cita indicada.", error.getMessage());
                } else if (resultado.equals("CODIGO_HTTP")) {
                    assertTrue(error.getMessage().contains(Integer.toString(codigo)));
                }
                assertEquals(1, http.peticiones.size());
            }

            @ParameterizedTest(name = "{0}")
            @CsvFileSource(resources = "/cdu20/cliente-http-ids-invalidos.csv", numLinesToSkip = 1, delimiter = ';')
            @DisplayName("CH-CJ · id null, vacío o blanco no genera petición")
            void idInvalido(String id, String tokenId) {
                String idCita = switch (tokenId) {
                    case "NULL" -> null;
                    case "VACIO" -> "";
                    default -> "   ";
                };

                assertThrows(IllegalArgumentException.class, () -> cliente.buscarCita(idCita));
                assertTrue(http.peticiones.isEmpty());
            }

            @ParameterizedTest(name = "{0}")
            @CsvFileSource(resources = "/cdu20/cliente-http-transporte.csv", numLinesToSkip = 1, delimiter = ';')
            @DisplayName("CH-CJ · IO e interrupción se convierten en error de comunicación")
            void errorTransporte(String id, String tipo) {
                if (tipo.equals("IO")) http.falloRed = new IOException("sin conexión");
                else http.interrupcion = new InterruptedException("interrumpido");

                assertThrows(ErrorComunicacionException.class,
                        () -> cliente.registrarRealizacion("cita-1", new DatosRealizacionPrueba(null)));

                assertEquals(1, http.peticiones.size());
                if (tipo.equals("INTERRUPCION")) assertTrue(Thread.currentThread().isInterrupted());
                else assertFalse(Thread.currentThread().isInterrupted());
            }

            @Test
            @DisplayName("CH-CJ-12 · una URL no interpretable falla antes del envío")
            void urlInvalida() {
                ClienteRealizacionPruebaHttp clienteConUrlInvalida =
                        new ClienteRealizacionPruebaHttp("http://[invalida", http);

                assertThrows(IllegalArgumentException.class,
                        () -> clienteConUrlInvalida.buscarCita("cita-1"));
                assertTrue(http.peticiones.isEmpty());
            }
        }

        @Nested
        @DisplayName("Clases inválidas de constructor")
        class Constructores {
            @Test
            @DisplayName("CH-CT-01 · URL null se rechaza")
            void urlObligatoria() {
                assertThrows(NullPointerException.class, () -> new ClienteRealizacionPruebaHttp(null, http));
            }

            @Test
            @DisplayName("CH-CT-02 · HttpClient null se rechaza")
            void clienteHttpObligatorio() {
                assertThrows(NullPointerException.class,
                        () -> new ClienteRealizacionPruebaHttp("http://localhost:7070", null));
            }
        }
    }

    @Nested
    @DisplayName("Integración HTTP con servidor local")
    class IntegracionHttp {
        private HttpServer servidor;
        private AtomicReference<String> metodo;
        private AtomicReference<String> ruta;
        private AtomicReference<String> cuerpo;
        private AtomicReference<Integer> estado;
        private AtomicReference<String> respuesta;

        @BeforeEach
        void setUp() throws IOException {
            metodo = new AtomicReference<>();
            ruta = new AtomicReference<>();
            cuerpo = new AtomicReference<>();
            estado = new AtomicReference<>();
            respuesta = new AtomicReference<>();
            servidor = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            servidor.createContext("/", exchange -> {
                metodo.set(exchange.getRequestMethod());
                ruta.set(exchange.getRequestURI().toString());
                cuerpo.set(new String(exchange.getRequestBody().readAllBytes()));
                byte[] datos = respuesta.get().getBytes();
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(estado.get(), datos.length);
                if (datos.length > 0) exchange.getResponseBody().write(datos);
                exchange.close();
            });
            servidor.start();
        }

        @AfterEach
        void tearDown() {
            servidor.stop(0);
        }

        @Nested
        @DisplayName("Each use · contrato HTTP")
        class EachUseIntegracion {
            @ParameterizedTest(name = "{0}")
            @CsvFileSource(resources = "/cdu20/cliente-http-each-use.csv", numLinesToSkip = 1, delimiter = ';')
            @DisplayName("IT-CH-EU · GET y POST contra servidor local")
            void contratoReal(String id, String operacion, int codigo, String tokenBody,
                              String tokenIncidencias) {
                estado.set(codigo);
                respuesta.set(body(tokenBody));
                ClienteRealizacionPrueba cliente = new ClienteRealizacionPruebaHttp(
                        "http://localhost:" + servidor.getAddress().getPort());

                CitaPaciente resultado = invocar(cliente, operacion, tokenIncidencias);

                assertEquals("cita-1", resultado.id());
                assertEquals(operacion, metodo.get());
                assertEquals("/citas/cita-1" + (operacion.equals("POST") ? "/realizacion" : ""), ruta.get());
                if (operacion.equals("POST")) {
                    assertTrue(cuerpo.get().contains(tokenIncidencias.equals("DTO_NULO")
                            ? "\"incidencias\":null" : "\"incidencias\":\"Retraso\""));
                }
            }
        }

        @Nested
        @DisplayName("Pairwise · integración del contrato HTTP")
        class PairwiseIntegracion {
            @ParameterizedTest(name = "{0}")
            @CsvFileSource(resources = "/cdu20/cliente-http-pairwise.csv", numLinesToSkip = 1, delimiter = ';')
            @DisplayName("IT-CH-PW · pares operación/status/cuerpo en HTTP real local")
            void combinaContrato(String id, String operacion, String tokenStatus,
                                 String tokenBody, String resultadoEsperado) {
                estado.set(codigo(operacion, tokenStatus));
                respuesta.set(body(tokenBody));
                ClienteRealizacionPrueba cliente = new ClienteRealizacionPruebaHttp(
                        "http://localhost:" + servidor.getAddress().getPort());

                if (resultadoEsperado.equals("CITA")) {
                    assertEquals("cita-1", invocar(cliente, operacion, "DTO_NULO").id());
                } else {
                    assertThrows(ErrorComunicacionException.class,
                            () -> invocar(cliente, operacion, "DTO_NULO"));
                }
                assertEquals(operacion, metodo.get());
            }
        }

        @Nested
        @DisplayName("Conjetura de errores · integración HTTP")
        class ErrorGuessingIntegracion {
            @ParameterizedTest(name = "{0}")
            @CsvFileSource(resources = "/cdu20/cliente-http-error-guessing.csv", numLinesToSkip = 1, delimiter = ';')
            @DisplayName("IT-CH-CJ · respuesta HTTP incorrecta se comunica como error")
            void respuestaIncorrecta(String id, String operacion, int codigo,
                                     String tokenBody, String resultado) {
                estado.set(codigo);
                respuesta.set(body(tokenBody));
                ClienteRealizacionPrueba cliente = new ClienteRealizacionPruebaHttp(
                        "http://localhost:" + servidor.getAddress().getPort());

                assertThrows(ErrorComunicacionException.class,
                        () -> invocar(cliente, operacion, "DTO_NULO"));
            }
        }
    }

    private static CitaPaciente invocar(ClienteRealizacionPrueba cliente, String operacion,
                                        String tokenIncidencias) {
        if (operacion.equals("GET")) return cliente.buscarCita("cita-1");
        DatosRealizacionPrueba datos = tokenIncidencias.equals("DTO_NULO")
                ? null : new DatosRealizacionPrueba(tokenIncidencias.equals("NULL") ? null : "Retraso");
        return cliente.registrarRealizacion("cita-1", datos);
    }

    private static int codigo(String operacion, String tokenStatus) {
        if (tokenStatus.equals("ESPERADO")) return operacion.equals("GET") ? 200 : 201;
        return operacion.equals("GET") ? 201 : 200;
    }

    private static String body(String token) {
        return switch (token) {
            case "VACIO" -> "";
            case "MALFORMADO", "NO_JSON" -> "no-json";
            case "ERROR_CITA" -> "{\"error\":\"No existe la cita indicada.\"}";
            case "FECHA_INVALIDA" -> CITA.replace("2026-11-30T10:00:00", "2026-02-31T10:00:00");
            case "CITA_REALIZADA" -> CITA.replace("ASIGNADA", "REALIZADA");
            default -> CITA;
        };
    }
}
