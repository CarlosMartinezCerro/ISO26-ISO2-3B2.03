package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.Servidor;
import es.uclm.esi.iso2.radiodiagnostico.informe.Imagen;
import es.uclm.esi.iso2.radiodiagnostico.informe.ImagenRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.informe.ServicioHistorialPruebasImpl;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudPrueba;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudRepositorioEnMemoria;
import io.javalin.Javalin;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Prueba de integración de la API REST del CdU10 (GET /historial) con el servicio y los
 * repositorios en memoria del CdU17 y del CdU25. Queda fuera de las unidades del diseño de pruebas
 * porque necesita arrancar Javalin.
 */
@DisplayName("CdU10 · API REST GET /historial")
class RutasHistorialPruebasTest {

    private final HttpClient http = HttpClient.newHttpClient();
    private Javalin app;

    @BeforeEach
    void arrancarServidor() {
        ImagenRepositorioEnMemoria imagenes = new ImagenRepositorioEnMemoria();
        imagenes.guardar(new Imagen("IMG-001", "INF-10", "12345678Z", "MED-1", "TAC", "torax.dcm",
                new byte[] {1, 2}, LocalDateTime.of(2026, 5, 10, 10, 0), "PACS-1"));
        SolicitudRepositorioEnMemoria solicitudes = new SolicitudRepositorioEnMemoria();
        solicitudes.guardar(new SolicitudPrueba("SOL-001", "12345678Z", "Resonancia magnética",
                PrioridadSolicitud.ORDINARIO, EstadoSolicitud.PENDIENTE));
        app = Servidor.crear(new RutasHistorialPruebas(new ControladorHistorialPruebas(
                new ServicioHistorialPruebasImpl(imagenes, solicitudes)))).start(0);
    }

    @AfterEach
    void pararServidor() {
        app.stop();
    }

    @Test
    @DisplayName("RH-01 · Devuelve 200 con las pruebas realizadas y solicitadas del paciente")
    void devuelveElHistorial() throws Exception {
        HttpResponse<String> respuesta = get("?dniPaciente=12345678Z");

        assertEquals(200, respuesta.statusCode());
        String cuerpo = respuesta.body();
        assertTrue(cuerpo.contains("\"correcto\":true"), cuerpo);
        assertTrue(cuerpo.contains("\"idPrueba\":\"IMG-001\""), cuerpo);
        assertTrue(cuerpo.contains("\"estado\":\"REALIZADA\""), cuerpo);
        assertTrue(cuerpo.contains("\"fecha\":\"2026-05-10T10:00:00\""), cuerpo);
        assertTrue(cuerpo.contains("\"idPrueba\":\"SOL-001\""), cuerpo);
        assertTrue(cuerpo.contains("\"estado\":\"PENDIENTE\""), cuerpo);
        assertTrue(cuerpo.indexOf("IMG-001") < cuerpo.indexOf("SOL-001"), "primero las realizadas");
    }

    @Test
    @DisplayName("RH-02 · Un paciente sin pruebas devuelve 200 con la lista vacía (A2)")
    void pacienteSinPruebas() throws Exception {
        HttpResponse<String> respuesta = get("?dniPaciente=87654321X");

        assertEquals(200, respuesta.statusCode());
        assertTrue(respuesta.body().contains("\"pruebas\":[]"), respuesta.body());
        assertTrue(respuesta.body().contains("no tiene pruebas históricas"), respuesta.body());
    }

    @ParameterizedTest(name = "RH-03 · consulta [{0}] → 400")
    @ValueSource(strings = {"", "?dniPaciente=", "?dniPaciente=%20%20"})
    @DisplayName("RH-03 · Sin DNI, con DNI vacío o en blanco devuelve 400 con mensaje (A1)")
    void dniNoValidoDevuelve400(String consulta) throws Exception {
        HttpResponse<String> respuesta = get(consulta);

        assertEquals(400, respuesta.statusCode());
        assertTrue(respuesta.body().contains("\"correcto\":false"), respuesta.body());
        assertTrue(respuesta.body().contains("El DNI del paciente es obligatorio."), respuesta.body());
    }

    private HttpResponse<String> get(String consulta) throws IOException, InterruptedException {
        URI uri = URI.create("http://localhost:" + app.port() + RutasHistorialPruebas.RUTA_HISTORIAL + consulta);
        return http.send(HttpRequest.newBuilder(uri).GET().build(), HttpResponse.BodyHandlers.ofString());
    }
}
