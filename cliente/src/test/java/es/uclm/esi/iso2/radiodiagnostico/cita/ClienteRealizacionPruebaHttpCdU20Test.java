package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU20 · ClienteRealizacionPruebaHttp")
class ClienteRealizacionPruebaHttpCdU20Test {
    private static final String CITA = "{\"id\":\"cita-1\",\"idSolicitud\":\"sol-1\",\"dniPaciente\":\"12345678A\",\"tipoPrueba\":\"RM\",\"fechaHora\":\"2026-11-30T10:00:00\",\"sala\":\"Sala 1\",\"estado\":\"ASIGNADA\"}";
    private HttpServer servidor;
    private AtomicReference<String> metodo;
    private AtomicReference<String> ruta;
    private AtomicReference<String> cuerpo;
    private AtomicReference<Integer> estado;
    private AtomicReference<String> respuesta;
    private ClienteRealizacionPrueba cliente;

    @BeforeEach
    void setUp() throws Exception {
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
            exchange.getResponseBody().write(datos);
            exchange.close();
        });
        servidor.start();
        cliente = new ClienteRealizacionPruebaHttp("http://localhost:" + servidor.getAddress().getPort());
    }

    @AfterEach
    void tearDown() {
        servidor.stop(0);
    }

    @Nested
    @DisplayName("Each use")
    class EachUse {
        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu20/cliente-http-each-use.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("CH-EU · envía la operación y parsea la cita confirmada por el servidor")
        void operaConElContratoHttp(String id, String operacion, int codigo, String token, String resultado) {
            prepararRespuesta(codigo, token);
            CitaPaciente cita = operacion.equals("GET")
                    ? cliente.buscarCita("cita-1")
                    : cliente.registrarRealizacion("cita-1", new DatosRealizacionPrueba("Retraso"));

            assertEquals("cita-1", cita.id());
            assertEquals(operacion.equals("GET") ? "ASIGNADA" : "REALIZADA", cita.estado());
            assertEquals(LocalDateTime.of(2026, 11, 30, 10, 0), cita.fechaHora());
            assertEquals(operacion, metodo.get());
            assertEquals(operacion.equals("GET") ? "/citas/cita-1" : "/citas/cita-1/realizacion", ruta.get());
            if (operacion.equals("POST")) {
                assertTrue(cuerpo.get().contains("\"incidencias\":\"Retraso\""));
            }
        }
    }

    @Nested
    @DisplayName("Pairwise")
    class Pairwise {
        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu20/cliente-http-pairwise.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("CH-PW · combina operación, estado HTTP y cuerpo")
        void combinaFactores(String id, String operacion, int codigo, String token,
                             String resultado) {
            prepararRespuesta(codigo, token);
            if (resultado.equals("CITA")) {
                CitaPaciente cita = cliente.buscarCita("cita-1");
                assertEquals("cita-1", cita.id());
            } else {
                assertThrows(ErrorComunicacionException.class, () -> {
                    if (operacion.equals("GET")) cliente.buscarCita("cita-1");
                    else cliente.registrarRealizacion("cita-1", new DatosRealizacionPrueba(null));
                });
            }
            assertEquals(operacion, metodo.get());
        }
    }

    @Nested
    @DisplayName("Conjetura de errores")
    class ErrorGuessing {
        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu20/cliente-http-error-guessing.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("CH-CJ · una respuesta no aceptada o mal formada causa error de comunicación")
        void rechazaRespuestaIncorrecta(String id, String operacion, int codigo, String token, String resultado) {
            prepararRespuesta(codigo, token);
            ErrorComunicacionException error = assertThrows(ErrorComunicacionException.class,
                    () -> cliente.buscarCita("cita-1"));
            if (resultado.equals("ERROR_HTTP")) {
                assertEquals("No existe la cita indicada.", error.getMessage());
            }
        }
    }

    private void prepararRespuesta(int codigo, String token) {
        estado.set(codigo);
        respuesta.set(switch (token) {
            case "CITA_REALIZADA" -> CITA.replace("ASIGNADA", "REALIZADA");
            case "ERROR_CITA" -> "{\"error\":\"No existe la cita indicada.\"}";
            case "MALFORMADO" -> "no-json";
            default -> CITA;
        });
    }
}
