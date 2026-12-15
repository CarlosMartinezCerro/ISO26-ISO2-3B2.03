package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import es.uclm.esi.iso2.radiodiagnostico.Servidor;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.ResultadoEstadisticas;
import io.javalin.Javalin;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU36 · RutasEstadisticas")
class RutasEstadisticasCdU36Test {

    private final ControladorEstadisticas controlador = mock(ControladorEstadisticas.class);
    private Javalin app;

    @AfterEach
    void detenerServidor() {
        if (app != null) {
            app.stop();
        }
    }

    @Nested
    @DisplayName("Each use")
    class EachUse {

        @Test
        @DisplayName("RC-EU-02: el controlador es obligatorio")
        void rechazaControladorNulo() {
            assertThrows(NullPointerException.class, () -> new RutasEstadisticas(null));
        }

        @Test
        @DisplayName("RC-EU-05: registrar requiere aplicación Javalin")
        void registrarConAplicacionNula() {
            assertThrows(NullPointerException.class,
                    () -> new RutasEstadisticas(controlador).registrar(null));
        }

        @Test
        @DisplayName("RC-PF-01: resultado null produce error HTTP 500")
        void resultadoNulo() throws Exception {
            when(controlador.getEstadisticas()).thenReturn(null);
            iniciarServidor();

            HttpResponse<String> respuesta = get();

            assertEquals(500, respuesta.statusCode());
        }
    }

    @Nested
    @DisplayName("Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu36/rutas-estadisticas-pairwise.csv",
                delimiter = '|', numLinesToSkip = 1)
        @DisplayName("RC-EU-03..04: estado HTTP y cuerpo para resultado correcto o error")
        void estadoYJsonSegunResultado(String id, boolean correcto, int estadoEsperado) throws Exception {
            when(controlador.getEstadisticas()).thenReturn(
                    new ResultadoEstadisticas(correcto, correcto ? "ok" : "error", null));
            iniciarServidor();

            HttpResponse<String> respuesta = get();

            assertEquals(estadoEsperado, respuesta.statusCode(), id);
            assertTrue(respuesta.body().contains("\"correcto\":" + correcto), id);
        }
    }

    private void iniciarServidor() {
        app = Servidor.crear(new RutasEstadisticas(controlador)).start(0);
    }

    private HttpResponse<String> get() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + app.port() + RutasEstadisticas.RUTA_ESTADISTICAS))
                .GET()
                .build();
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
    }
}
