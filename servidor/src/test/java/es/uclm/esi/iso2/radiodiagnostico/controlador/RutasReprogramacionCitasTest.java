package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.Servidor;
import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioReprogramacionCitasImpl;
import io.javalin.Javalin;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Prueba la API REST del CdU26 de extremo a extremo, con el servidor arrancado en un puerto libre. */
class RutasReprogramacionCitasTest {

    private static final String DATOS =
            "{\"nuevaFechaHora\":\"2099-01-02T12:00\",\"motivo\":\"Avería del equipo\"}";

    private final HttpClient http = HttpClient.newHttpClient();
    private CitaRepositorioEnMemoria citas;
    private Javalin app;

    @BeforeEach
    void arrancarServidor() {
        citas = new CitaRepositorioEnMemoria();
        citas.guardar(new Cita("CITA-SOL-001", "SOL-001", "FICTICIO-001", "Radiografía",
                LocalDateTime.of(2099, 1, 1, 9, 30), "SALA-RX-1", EstadoCita.CONFIRMADA));
        arrancar(citas);
    }

    @AfterEach
    void pararServidor() {
        app.stop();
    }

    @Test
    void reprogramacionCorrectaDevuelve200YCambiaLaCita() throws Exception {
        HttpResponse<String> respuesta = post("CITA-SOL-001", DATOS);

        assertEquals(200, respuesta.statusCode());
        assertTrue(respuesta.body().contains("\"correcto\":true"));
        Cita cita = citas.buscarPorId("CITA-SOL-001").orElseThrow();
        assertEquals(LocalDateTime.of(2099, 1, 2, 12, 0), cita.fechaHora());
        assertEquals(EstadoCita.ASIGNADA, cita.estado());
        assertEquals("Avería del equipo", cita.motivoCambio());
    }

    @Test
    void rechazoDevuelve400ConLaCausa() throws Exception {
        HttpResponse<String> respuesta = post("CITA-SOL-999", DATOS);

        assertEquals(400, respuesta.statusCode());
        assertTrue(respuesta.body().contains("\"correcto\":false"));
        assertTrue(respuesta.body().contains("No existe la cita CITA-SOL-999."));
    }

    @Test
    void cuerpoMalFormadoDevuelve400() throws Exception {
        for (String cuerpo : List.of("esto no es json", "null",
                "{\"nuevaFechaHora\":\"mañana\",\"motivo\":\"Avería\"}")) {
            HttpResponse<String> respuesta = post("CITA-SOL-001", cuerpo);

            assertEquals(400, respuesta.statusCode(), cuerpo);
            assertTrue(respuesta.body().contains(RutasReprogramacionCitas.PETICION_MAL_FORMADA), cuerpo);
        }
    }

    @Test
    void buscaPorCodigoYPorDni() throws Exception {
        for (String texto : List.of("CITA-SOL-001", "FICTICIO-001")) {
            HttpResponse<String> respuesta = buscar("?texto=" + texto);

            assertEquals(200, respuesta.statusCode());
            assertTrue(respuesta.body().contains("\"id\":\"CITA-SOL-001\""), respuesta.body());
            assertTrue(respuesta.body().contains("\"fechaHora\":\"2099-01-01T09:30:00\""), respuesta.body());
        }
    }

    @Test
    void busquedaSinResultadosOSinTextoDevuelveListaVacia() throws Exception {
        for (String consulta : List.of("?texto=FICTICIO-999", "")) {
            HttpResponse<String> respuesta = buscar(consulta);

            assertEquals(200, respuesta.statusCode());
            assertEquals("[]", respuesta.body());
        }
    }

    @Test
    void falloDelRepositorioAlBuscarDevuelve500SinDetalles() throws Exception {
        app.stop();
        arrancar(new CitaRepositorioEnMemoria() {
            @Override
            public Optional<Cita> buscarPorId(String id) {
                throw new IllegalStateException("detalle interno");
            }
        });

        HttpResponse<String> respuesta = buscar("?texto=CITA-SOL-001");

        assertEquals(500, respuesta.statusCode());
        assertFalse(respuesta.body().contains("detalle interno"));
    }

    private void arrancar(CitaRepositorioEnMemoria repositorio) {
        app = Servidor.crear(new RutasReprogramacionCitas(new ControladorReprogramacionCitas(
                new ServicioReprogramacionCitasImpl(repositorio)))).start(0);
    }

    private HttpResponse<String> buscar(String consulta) throws Exception {
        return http.send(HttpRequest.newBuilder(uri(RutasReprogramacionCitas.RUTA_BUSQUEDA + consulta))
                .GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String idCita, String cuerpo) throws Exception {
        return http.send(HttpRequest.newBuilder(uri("/citas/" + idCita + "/reprogramacion"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(cuerpo))
                .build(), HttpResponse.BodyHandlers.ofString());
    }

    private URI uri(String ruta) {
        return URI.create("http://localhost:" + app.port() + ruta);
    }
}
