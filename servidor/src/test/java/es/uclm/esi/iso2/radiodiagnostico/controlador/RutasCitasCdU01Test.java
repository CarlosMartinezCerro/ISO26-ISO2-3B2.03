package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioCitas;
import io.javalin.Javalin;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU01 · RutasCitas (prueba de integración MC/DC)")
class RutasCitasCdU01Test {

    private static final String DNI = "12345678Z";
    private final HttpClient http = HttpClient.newHttpClient();
    private ServicioCitas servicio;
    private Javalin app;
    private String dniSesion;

    @BeforeEach
    void iniciarRuta() {
        servicio = mock(ServicioCitas.class);
        when(servicio.buscarCitasPorPaciente(DNI)).thenReturn(List.of());
        app = Javalin.create();
        app.before(RutasCitas.RUTA_CITAS, ctx -> {
            if (!"NULO".equals(dniSesion)) {
                ctx.sessionAttribute("dniPaciente", "BLANCO".equals(dniSesion) ? "   " : dniSesion);
            }
        });
        new RutasCitas(new ControladorCitas(servicio)).registrar(app);
        app.start(0);
    }

    @AfterEach
    void cerrarRuta() {
        if (app != null) {
            app.stop();
        }
    }

    @Nested
    @DisplayName("MC/DC · sesión")
    class Mcdc {
        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu01/rt-mcdc.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("RT-MC · DNI nulo, blanco o válido")
        void aplicaLaDecisionDeAutenticacion(String id, String tokenDni, int estadoEsperado) throws Exception {
            dniSesion = switch (tokenDni) {
                case "D1" -> DNI;
                default -> tokenDni;
            };

            HttpResponse<String> respuesta = http.send(
                    HttpRequest.newBuilder(URI.create("http://localhost:" + app.port() + "/citas"))
                            .GET().build(),
                    HttpResponse.BodyHandlers.ofString());

            assertEquals(estadoEsperado, respuesta.statusCode());
            if (estadoEsperado == 401) {
                assertTrue(respuesta.body().contains("no está autenticado"));
                verify(servicio, never()).buscarCitasPorPaciente(DNI);
            } else {
                assertEquals("[]", respuesta.body());
                verify(servicio).buscarCitasPorPaciente(DNI);
            }
        }
    }
}
