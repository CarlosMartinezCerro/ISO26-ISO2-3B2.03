package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import es.uclm.esi.iso2.radiodiagnostico.Servidor;
import es.uclm.esi.iso2.radiodiagnostico.informe.HistorialClinicoNoDisponibleException;
import es.uclm.esi.iso2.radiodiagnostico.informe.Informe;
import es.uclm.esi.iso2.radiodiagnostico.informe.InformeResumen;
import io.javalin.Javalin;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class RutasInformeCdU18Test {

    private final HttpClient http = HttpClient.newHttpClient();
    private ControladorInforme controlador;
    private Javalin app;

    @BeforeEach
    void arrancar() {
        controlador = Mockito.mock(ControladorInforme.class);
        app = Servidor.crear(new RutasInforme(controlador)).start(0);
    }

    @AfterEach
    void parar() {
        if (app != null) {
            app.stop();
        }
    }

    @Nested
    @DisplayName("Each use")
    class EachUse {

        @Test
        @DisplayName("RI-EU-01: lista informes con DNI válido")
        void listaInformes() throws Exception {
            when(controlador.listarInformes("87654321B"))
                    .thenReturn(List.of(new InformeResumen(1, "Radiologia",
                            LocalDate.of(2026, 11, 23))));

            HttpResponse<String> respuesta = get("/informes?dniPaciente=87654321B");

            assertEquals(200, respuesta.statusCode());
            assertTrue(respuesta.body().contains("\"id\":1"));
            verify(controlador).listarInformes("87654321B");
        }

        @Test
        @DisplayName("RI-EU-02: obtiene detalle con ID válido")
        void obtieneDetalle() throws Exception {
            when(controlador.obtenerInforme(1)).thenReturn(informeValido().conId(1));

            HttpResponse<String> respuesta = get("/informes/1");

            assertEquals(200, respuesta.statusCode());
            assertTrue(respuesta.body().contains("\"id\":1"));
            verify(controlador).obtenerInforme(1);
        }
    }

    @Nested
    @DisplayName("Valores límite")
    class ValoresLimite {

        @Test
        @DisplayName("RI-MC-02: DNI ausente responde 400")
        void dniAusente() throws Exception {
            HttpResponse<String> respuesta = get("/informes");

            assertEquals(400, respuesta.statusCode());
            verifyNoInteractions(controlador);
        }

        @Test
        @DisplayName("RI-MC-03: DNI blanco responde 400")
        void dniBlanco() throws Exception {
            HttpResponse<String> respuesta = get("/informes?dniPaciente=%20");

            assertEquals(400, respuesta.statusCode());
            verifyNoInteractions(controlador);
        }

        @Test
        @DisplayName("RI-MC-05: ID cero responde 400")
        void idCero() throws Exception {
            HttpResponse<String> respuesta = get("/informes/0");

            assertEquals(400, respuesta.statusCode());
            verifyNoInteractions(controlador);
        }

        @Test
        @DisplayName("RI-CJ-01: ID no numérico responde 400")
        void idNoNumerico() throws Exception {
            HttpResponse<String> respuesta = get("/informes/abc");

            assertEquals(400, respuesta.statusCode());
            verifyNoInteractions(controlador);
        }
    }

    @Nested
    @DisplayName("Conjetura de errores")
    class ConjeturaErrores {

        @Test
        @DisplayName("RI-CJ-02: historial no disponible responde 503")
        void historialNoDisponible() throws Exception {
            doThrow(new HistorialClinicoNoDisponibleException("caido"))
                    .when(controlador).listarInformes("87654321B");

            HttpResponse<String> respuesta = get("/informes?dniPaciente=87654321B");

            assertEquals(503, respuesta.statusCode());
        }

        @Test
        @DisplayName("RI-CJ-03: informe inexistente responde 404")
        void informeInexistente() throws Exception {
            doThrow(new es.uclm.esi.iso2.radiodiagnostico.informe.InformeNoEncontradoException(9))
                    .when(controlador).obtenerInforme(9);

            HttpResponse<String> respuesta = get("/informes/9");

            assertEquals(404, respuesta.statusCode());
        }
    }

    private HttpResponse<String> get(String ruta) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + app.port() + ruta))
                .GET()
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static Informe informeValido() {
        return new Informe("12345678A", "87654321B", "Radiologia", "Motivo",
                "Consulta", "Diagnostico", "", "", false,
                LocalDate.of(2026, 11, 23), "");
    }
}
