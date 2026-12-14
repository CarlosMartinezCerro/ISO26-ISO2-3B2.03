package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.Servidor;
import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaMedico;
import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaMedicoRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.CancelacionRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import es.uclm.esi.iso2.radiodiagnostico.informeoperativo.ServicioInformesOperativosImpl;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudRepositorioEnMemoria;
import io.javalin.Javalin;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** CdU32: prueba de integración de {@code GET /informes-operativos}. */
class RutasInformesOperativosTest {

    private final HttpClient http = HttpClient.newHttpClient();
    private Javalin app;

    @BeforeEach
    void arrancarServidor() {
        AgendaMedicoRepositorioEnMemoria agendas = new AgendaMedicoRepositorioEnMemoria();
        CitaRepositorioEnMemoria citas = new CitaRepositorioEnMemoria();
        LocalDate dia = LocalDate.of(2026, 12, 1);
        agendas.guardar(new AgendaMedico("11111111H", dia, LocalTime.of(9, 0), LocalTime.of(10, 0), "S1"));
        citas.guardar(new Cita("c1", "s1", "12345678Z", "RX", dia.atTime(9, 0), "S1", EstadoCita.ASIGNADA));
        app = Servidor.crear(new RutasInformesOperativos(new ControladorInformesOperativos(
                new ServicioInformesOperativosImpl(agendas, citas, new SolicitudRepositorioEnMemoria(),
                        new CancelacionRepositorioEnMemoria())))).start(0);
    }

    @AfterEach
    void pararServidor() {
        app.stop();
    }

    @Test
    void generarDevuelve200ConElInforme() throws Exception {
        HttpResponse<String> respuesta = pedir("?desde=2026-12-01&hasta=2026-12-31");

        assertEquals(200, respuesta.statusCode());
        assertTrue(respuesta.body().contains("\"fecha\":\"2026-12-01\""));
        assertTrue(respuesta.body().contains("\"porcentajeOcupacion\":50.0"));
    }

    @Test
    void sinFechasDevuelve400() throws Exception {
        HttpResponse<String> respuesta = pedir("");

        assertEquals(400, respuesta.statusCode());
        assertTrue(respuesta.body().contains("La fecha desde es obligatoria."));
    }

    @Test
    void fechaMalEscritaDevuelve400() throws Exception {
        assertEquals(400, pedir("?desde=01-12-2026&hasta=2026-12-31").statusCode());
    }

    @Test
    void desdePosteriorAHastaDevuelve400() throws Exception {
        assertEquals(400, pedir("?desde=2026-12-31&hasta=2026-12-01").statusCode());
    }

    private HttpResponse<String> pedir(String consulta) throws IOException, InterruptedException {
        HttpRequest peticion = HttpRequest.newBuilder(
                URI.create("http://localhost:" + app.port() + RutasInformesOperativos.RUTA + consulta)).GET().build();
        return http.send(peticion, HttpResponse.BodyHandlers.ofString());
    }
}
