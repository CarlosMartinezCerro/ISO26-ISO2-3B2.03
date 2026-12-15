package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import es.uclm.esi.iso2.radiodiagnostico.Servidor;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioCitasImpl;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.CambioPrioridad;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.CambioPrioridadRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ServicioGestionPrioridadesImpl;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudPrueba;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudRepositorioEnMemoria;
import io.javalin.Javalin;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Prueba la API REST del CdU30 de extremo a extremo, con el servidor arrancado en un puerto libre.
 * Son los casos de integración RT del apartado 6.4 de docs/testing/CdU30-diseno-pruebas.md.
 * Todos los datos son ficticios (RGPD).
 */
@DisplayName("CdU30 · RutasGestionPrioridades")
class RutasGestionPrioridadesTest {

    private static final String MAL_FORMADA = "La petición de prioridad no tiene un formato válido.";
    private static final String CAMBIO = "{\"prioridad\":\"URGENTE\",\"motivo\":\"Empeoramiento clínico\"}";

    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();
    private SolicitudRepositorioEnMemoria solicitudes;
    private CambioPrioridadRepositorioEnMemoria cambios;
    private Javalin app;

    @AfterEach
    void pararServidor() {
        if (app != null) {
            app.stop();
        }
    }

    @Test
    @DisplayName("RT-01: pendientes ordenadas por prioridad y antigüedad")
    void pendientesOrdenadas() throws Exception {
        arrancar(false);

        JsonNode cuerpo = comprobar(get("/solicitudes/prioridades"), 200, true);

        assertEquals(List.of("SOL-002", "SOL-001"), ids(cuerpo.get("solicitudes")));
    }

    @Test
    @DisplayName("RT-02: prioridad en minúsculas en la URL (SU-11)")
    void prioridadEnMinusculas() throws Exception {
        arrancar(false);

        JsonNode cuerpo = comprobar(get("/solicitudes/prioridades?prioridad=urgente"), 200, true);

        assertEquals(List.of("SOL-002"), ids(cuerpo.get("solicitudes")));
    }

    @Test
    @DisplayName("RT-03: prioridad que no existe")
    void prioridadQueNoExiste() throws Exception {
        arrancar(false);

        assertEquals(MAL_FORMADA, comprobar(get("/solicitudes/prioridades?prioridad=MUY_ALTA"), 400, false)
                .get("mensaje").asText());
    }

    @Test
    @DisplayName("RT-04: el repositorio falla al consultar")
    void falloAlConsultar() throws Exception {
        arrancar(true);

        assertEquals(ControladorGestionPrioridades.ERROR_CONSULTA,
                comprobar(get("/solicitudes/prioridades"), 500, false).get("mensaje").asText());
    }

    @Test
    @DisplayName("RT-05: cambio válido")
    void cambioValido() throws Exception {
        arrancar(false);

        comprobar(put("SOL-001", CAMBIO), 200, true);

        assertEquals(PrioridadSolicitud.URGENTE, solicitudes.buscarPorId("SOL-001").orElseThrow().prioridad());
        List<CambioPrioridad> registrados = cambios.buscarPorSolicitud("SOL-001");
        assertEquals(1, registrados.size());
        assertEquals("Empeoramiento clínico", registrados.get(0).motivo());
    }

    @Test
    @DisplayName("RT-06: la solicitud no existe")
    void noExiste() throws Exception {
        arrancar(false);

        assertEquals("No existe la solicitud SOL-999.",
                comprobar(put("SOL-999", CAMBIO), 404, false).get("mensaje").asText());
    }

    @Test
    @DisplayName("RT-07: la misma prioridad")
    void mismaPrioridad() throws Exception {
        arrancar(false);

        comprobar(put("SOL-002", CAMBIO), 400, false);
    }

    @Test
    @DisplayName("RT-08: solicitud ya citada")
    void yaCitada() throws Exception {
        arrancar(false);

        comprobar(put("SOL-003", CAMBIO), 400, false);
    }

    @Test
    @DisplayName("RT-09: cuerpo que no es JSON")
    void cuerpoQueNoEsJson() throws Exception {
        arrancar(false);

        assertEquals(MAL_FORMADA, comprobar(put("SOL-001", "{no es json"), 400, false).get("mensaje").asText());
    }

    @Test
    @DisplayName("RT-10: cuerpo null")
    void cuerpoNulo() throws Exception {
        arrancar(false);

        assertEquals(MAL_FORMADA, comprobar(put("SOL-001", "null"), 400, false).get("mensaje").asText());
    }

    @Test
    @DisplayName("RT-11: prioridad en minúsculas en el cuerpo (SU-11)")
    void prioridadEnMinusculasEnElCuerpo() throws Exception {
        arrancar(false);

        assertEquals(MAL_FORMADA, comprobar(put("SOL-001", "{\"prioridad\":\"urgente\",\"motivo\":\"Empeoramiento\"}"),
                400, false).get("mensaje").asText());
    }

    @Test
    @DisplayName("RT-12: el registro de cambios falla")
    void falloDelRegistro() throws Exception {
        arrancar(true);

        assertEquals(ControladorGestionPrioridades.ERROR_CAMBIO,
                comprobar(put("SOL-001", CAMBIO), 500, false).get("mensaje").asText());
        assertEquals(PrioridadSolicitud.ORDINARIO, solicitudes.buscarPorId("SOL-001").orElseThrow().prioridad());
    }

    @Test
    @DisplayName("RT-13: la ruta del CdU25 no choca con las del CdU30")
    void laRutaDelCdU25NoChoca() throws Exception {
        arrancar(false);

        HttpResponse<String> respuesta = get("/solicitudes/pendientes");

        assertEquals(200, respuesta.statusCode(), respuesta.body());
        JsonNode cuerpo = json.readTree(respuesta.body());
        assertTrue(cuerpo.isArray(), "el CdU25 devuelve una lista, no un resultado del CdU30");
        assertTrue(ids(cuerpo).contains("SOL-001"));
    }

    /** SOL-001 ORDINARIO, SOL-002 URGENTE (PENDIENTES) y SOL-003 URGENTE CITADA; o repositorios que fallan. */
    private void arrancar(boolean fallan) {
        solicitudes = fallan
                ? new SolicitudRepositorioEnMemoria() {
                    @Override
                    public List<SolicitudPrueba> buscarPorEstado(EstadoSolicitud estado) {
                        throw new IllegalStateException("detalle interno");
                    }
                }
                : new SolicitudRepositorioEnMemoria();
        cambios = fallan
                ? new CambioPrioridadRepositorioEnMemoria() {
                    @Override
                    public void guardar(CambioPrioridad cambio) {
                        throw new IllegalStateException("detalle interno");
                    }
                }
                : new CambioPrioridadRepositorioEnMemoria();
        solicitudes.guardar(solicitud("SOL-001", PrioridadSolicitud.ORDINARIO, EstadoSolicitud.PENDIENTE,
                LocalDateTime.of(2026, 12, 1, 9, 0)));
        solicitudes.guardar(solicitud("SOL-002", PrioridadSolicitud.URGENTE, EstadoSolicitud.PENDIENTE,
                LocalDateTime.of(2026, 12, 2, 9, 0)));
        solicitudes.guardar(solicitud("SOL-003", PrioridadSolicitud.URGENTE, EstadoSolicitud.CITADA,
                LocalDateTime.of(2026, 11, 30, 9, 0)));
        app = Servidor.crear(
                new RutasCitas(new ControladorCitas(new ServicioCitasImpl(solicitudes, new CitaRepositorioEnMemoria()))),
                new RutasGestionPrioridades(new ControladorGestionPrioridades(
                        new ServicioGestionPrioridadesImpl(solicitudes, cambios))));
        app.start(0);
    }

    private HttpResponse<String> get(String ruta) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + app.port() + ruta)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> put(String id, String cuerpo) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + app.port() + "/solicitudes/" + id
                                + "/prioridad"))
                        .header("Content-Type", "application/json")
                        .PUT(HttpRequest.BodyPublishers.ofString(cuerpo)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode comprobar(HttpResponse<String> respuesta, int codigo, boolean correcto) throws Exception {
        assertEquals(codigo, respuesta.statusCode(), respuesta.body());
        JsonNode cuerpo = json.readTree(respuesta.body());
        assertEquals(correcto, cuerpo.get("correcto").asBoolean(), respuesta.body());
        return cuerpo;
    }

    private static List<String> ids(JsonNode lista) {
        List<String> ids = new ArrayList<>();
        lista.forEach(elemento -> ids.add(elemento.get("id").asText()));
        return ids;
    }

    private static SolicitudPrueba solicitud(String id, PrioridadSolicitud prioridad, EstadoSolicitud estado,
                                             LocalDateTime fecha) {
        return new SolicitudPrueba(id, "FICTICIO-001", "00000001R", "Radiografía", prioridad, estado, fecha);
    }
}
