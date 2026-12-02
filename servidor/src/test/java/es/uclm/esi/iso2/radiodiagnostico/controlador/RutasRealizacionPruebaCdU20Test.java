package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import es.uclm.esi.iso2.radiodiagnostico.Servidor;
import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.RealizacionPrueba;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioRealizacionPruebaImpl;
import io.javalin.Javalin;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU20 · RutasRealizacionPrueba (integración HTTP)")
class RutasRealizacionPruebaCdU20Test {
    private CitaRepositorioEnMemoria repositorio;
    private Javalin app;

    @BeforeEach
    void setUp() {
        repositorio = new CitaRepositorioEnMemoria();
        repositorio.guardar(cita(EstadoCita.ASIGNADA));
        iniciar(new ServicioRealizacionPruebaImpl(repositorio));
    }

    @AfterEach
    void tearDown() {
        if (app != null) app.stop();
    }

    @Nested
    @DisplayName("Each use y clases de equivalencia")
    class EachUse {
        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu20/rutas-each-use.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("RT-EU · busca y registra una cita por HTTP")
        void operaPorHttp(String id, String operacion, int esperado) throws Exception {
            HttpResponse<String> response = operacion.equals("GET_EXISTENTE")
                    ? send("GET", "/citas/cita-1", null)
                    : send("POST", "/citas/cita-1/realizacion", "{\"incidencias\":\"Retraso\"}");
            assertEquals(esperado, response.statusCode());
            if (esperado == 201) {
                assertTrue(response.body().contains("REALIZADA"));
                assertEquals(EstadoCita.REALIZADA, repositorio.buscarPorId("cita-1").orElseThrow().estado());
            } else {
                assertTrue(response.body().contains("12345678A"));
            }
        }
    }

    @Nested
    @DisplayName("Conjetura de errores")
    class ErrorGuessing {
        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu20/rutas-error-guessing.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("RT-CJ · una cita ausente/no elegible o JSON mal formado se rechaza")
        void rechazaPeticionInvalida(String id, String operacion, int esperado) throws Exception {
            String ruta;
            String cuerpo;
            if (operacion.equals("GET_INEXISTENTE")) {
                ruta = "/citas/desconocida";
                cuerpo = null;
            } else if (operacion.equals("POST_JSON_MALFORMADO")) {
                ruta = "/citas/cita-1/realizacion";
                cuerpo = "{";
            } else if (operacion.equals("POST_NO_ELEGIBLE")) {
                assertTrue(repositorio.registrarRealizacion(cita(EstadoCita.REALIZADA),
                        new RealizacionPrueba("cita-1", null)));
                ruta = "/citas/cita-1/realizacion";
                cuerpo = "{}";
            } else {
                ruta = "/citas/desconocida/realizacion";
                cuerpo = "{}";
            }
            HttpResponse<String> response = send(operacion.startsWith("GET") ? "GET" : "POST", ruta, cuerpo);
            assertEquals(esperado, response.statusCode());
            assertTrue(response.body().contains("error"));
            if (operacion.equals("POST_NO_ELEGIBLE")) {
                assertEquals(EstadoCita.REALIZADA, repositorio.buscarPorId("cita-1").orElseThrow().estado());
            } else {
                assertEquals(EstadoCita.ASIGNADA, repositorio.buscarPorId("cita-1").orElseThrow().estado());
            }
        }

        @org.junit.jupiter.api.Test
        @DisplayName("RT-CJ-05 · el fallo de persistencia responde 500")
        void errorPersistenciaNoEsExito() throws Exception {
            CitaRepositorio repositorioFallido = mock(CitaRepositorio.class);
            when(repositorioFallido.buscarPorId("cita-1")).thenReturn(Optional.of(cita(EstadoCita.ASIGNADA)));
            when(repositorioFallido.registrarRealizacion(org.mockito.ArgumentMatchers.any(),
                    org.mockito.ArgumentMatchers.any())).thenThrow(new IllegalStateException("fallo persistencia"));
            app.stop();
            iniciar(new ServicioRealizacionPruebaImpl(repositorioFallido));

            HttpResponse<String> response = send("POST", "/citas/cita-1/realizacion", "{}");

            assertEquals(500, response.statusCode());
            assertTrue(response.body().contains("No se pudo completar"));
        }
    }

    private void iniciar(ServicioRealizacionPruebaImpl servicio) {
        app = Servidor.crear(new RutasRealizacionPrueba(new ControladorRealizacionPrueba(servicio)));
        app.start(0);
    }

    private HttpResponse<String> send(String method, String path, String body) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + app.port() + path));
        if (method.equals("POST")) {
            request.header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body));
        } else request.GET();
        return HttpClient.newHttpClient().send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static Cita cita(EstadoCita estado) {
        return new Cita("cita-1", "sol-1", "12345678A", "RM",
                LocalDateTime.of(2026, 11, 30, 10, 0), "Sala 1", estado);
    }
}
