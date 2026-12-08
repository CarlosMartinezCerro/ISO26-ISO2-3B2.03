package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import es.uclm.esi.iso2.radiodiagnostico.Servidor;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.HorarioCitacion;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.ParametrosRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.ServicioConfiguracionImpl;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.TipoPrueba;
import es.uclm.esi.iso2.radiodiagnostico.prueba.RegistroMedicosSimulado;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ServicioSolicitudesImpl;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudRepositorioEnMemoria;
import io.javalin.Javalin;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Prueba la API REST del CdU33 de extremo a extremo, con el servidor arrancado en un puerto libre.
 * Son los casos de integración RT del apartado 6.5 de docs/testing/CdU33-diseno-pruebas.md.
 * Todos los datos son ficticios (RGPD).
 */
@DisplayName("CdU33 · RutasConfiguracion")
class RutasConfiguracionTest {

    private static final String MAL_FORMADA = "La petición de configuración no tiene un formato válido.";
    private static final String HORARIO = "{\"horaApertura\":\"09:00\",\"horaCierre\":\"14:00\",\"duracionMinutos\":60}";

    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();
    private ParametrosRepositorioEnMemoria parametros;
    private Javalin app;

    @AfterEach
    void pararServidor() {
        if (app != null) {
            app.stop();
        }
    }

    @Test
    @DisplayName("RT-01: GET /parametros, valores por defecto")
    void consultarPorDefecto() throws Exception {
        arrancar(false);

        JsonNode cuerpo = comprobar(enviar("GET", "/parametros", null), 200, true);

        assertEquals(LocalTime.parse("08:00"), LocalTime.parse(cuerpo.get("horario").get("apertura").asText()));
        assertEquals(LocalTime.parse("20:00"), LocalTime.parse(cuerpo.get("horario").get("cierre").asText()));
        assertEquals(30, cuerpo.get("horario").get("duracionMinutos").asInt());
        assertEquals(TipoPrueba.POR_DEFECTO.stream().map(TipoPrueba::nombre).toList(), nombres(cuerpo));
    }

    @Test
    @DisplayName("RT-02: PUT del horario y GET")
    void cambiarHorario() throws Exception {
        arrancar(false);

        assertEquals("Horario actualizado: 09:00-14:00, citas de 60 minutos.",
                comprobar(enviar("PUT", "/parametros/horario", HORARIO), 200, true).get("mensaje").asText());

        JsonNode horario = comprobar(enviar("GET", "/parametros", null), 200, true).get("horario");
        assertEquals(LocalTime.parse("09:00"), LocalTime.parse(horario.get("apertura").asText()));
        assertEquals(LocalTime.parse("14:00"), LocalTime.parse(horario.get("cierre").asText()));
        assertEquals(60, horario.get("duracionMinutos").asInt());
    }

    @Test
    @DisplayName("RT-03: PUT del horario con duración 45")
    void duracionInvalida() throws Exception {
        arrancar(false);

        String cuerpo = "{\"horaApertura\":\"09:00\",\"horaCierre\":\"14:00\",\"duracionMinutos\":45}";
        assertTrue(comprobar(enviar("PUT", "/parametros/horario", cuerpo), 400, false).get("mensaje").asText()
                .contains("10, 15, 20, 30 o 60 minutos"));
        assertEquals(Optional.empty(), parametros.buscarHorario());
    }

    @Test
    @DisplayName("RT-04: PUT del horario con una hora mal escrita")
    void horaMalEscrita() throws Exception {
        arrancar(false);

        String cuerpo = "{\"horaApertura\":\"25:00\",\"horaCierre\":\"14:00\",\"duracionMinutos\":60}";
        assertEquals(MAL_FORMADA, comprobar(enviar("PUT", "/parametros/horario", cuerpo), 400, false)
                .get("mensaje").asText());
    }

    @Test
    @DisplayName("RT-05: DELETE del horario y GET")
    void restablecer() throws Exception {
        arrancar(false);
        parametros.guardarHorario(new HorarioCitacion(LocalTime.of(9, 0), LocalTime.of(14, 0), 60));

        assertEquals("Horario restablecido: 08:00-20:00, citas de 30 minutos.",
                comprobar(enviar("DELETE", "/parametros/horario", null), 200, true).get("mensaje").asText());

        assertEquals(LocalTime.parse("08:00"), LocalTime.parse(comprobar(enviar("GET", "/parametros", null), 200, true)
                .get("horario").get("apertura").asText()));
    }

    @Test
    @DisplayName("RT-06: POST de un tipo y GET")
    void alta() throws Exception {
        arrancar(false);

        assertEquals("Tipo de prueba Densitometría dado de alta.", comprobar(enviar("POST", "/parametros/tipos-prueba",
                "{\"nombre\":\"Densitometría\",\"admiteSeguimiento\":true}"), 200, true).get("mensaje").asText());

        List<String> nombres = nombres(comprobar(enviar("GET", "/parametros", null), 200, true));
        assertEquals("Densitometría", nombres.get(nombres.size() - 1));
    }

    @Test
    @DisplayName("RT-07: POST de un duplicado en minúsculas")
    void duplicado() throws Exception {
        arrancar(false);

        assertEquals("Ya existe el tipo de prueba tac.", comprobar(enviar("POST", "/parametros/tipos-prueba",
                "{\"nombre\":\"tac\",\"admiteSeguimiento\":true}"), 400, false).get("mensaje").asText());
    }

    @Test
    @DisplayName("RT-08: PUT de un tipo con espacio y tilde en la URL")
    void nombreCodificado() throws Exception {
        arrancar(false);

        comprobar(enviar("PUT", "/parametros/tipos-prueba/Resonancia%20magn%C3%A9tica",
                "{\"disponible\":false,\"admiteSeguimiento\":true}"), 200, true);

        assertEquals(new TipoPrueba("Resonancia magnética", true, false), parametros.buscarTiposPrueba().get(4));
    }

    @Test
    @DisplayName("RT-09: PUT de un tipo que no existe")
    void noExiste() throws Exception {
        arrancar(false);

        assertEquals("No existe el tipo de prueba Densitometría.", comprobar(enviar("PUT",
                "/parametros/tipos-prueba/Densitometr%C3%ADa", "{\"disponible\":true,\"admiteSeguimiento\":true}"),
                404, false).get("mensaje").asText());
    }

    @Test
    @DisplayName("RT-10: PUT que desactivaría el último tipo disponible")
    void ultimoDisponible() throws Exception {
        arrancar(false);
        TipoPrueba.POR_DEFECTO.stream().filter(tipo -> !tipo.nombre().equals("TAC")).forEach(tipo ->
                parametros.guardarTipoPrueba(new TipoPrueba(tipo.nombre(), tipo.admiteSeguimiento(), false)));

        assertEquals("Debe quedar al menos un tipo de prueba disponible.", comprobar(enviar("PUT",
                "/parametros/tipos-prueba/TAC", "{\"disponible\":false,\"admiteSeguimiento\":true}"), 400, false)
                .get("mensaje").asText());
    }

    @Test
    @DisplayName("RT-11: PUT del horario con el cuerpo null")
    void cuerpoNulo() throws Exception {
        arrancar(false);

        assertEquals(MAL_FORMADA, comprobar(enviar("PUT", "/parametros/horario", "null"), 400, false)
                .get("mensaje").asText());
    }

    @Test
    @DisplayName("RT-12: el repositorio falla al consultar y al guardar")
    void falloDelRepositorio() throws Exception {
        arrancar(true);

        assertEquals(ControladorConfiguracion.ERROR_CONSULTA, comprobar(enviar("GET", "/parametros", null), 500, false)
                .get("mensaje").asText());
        assertEquals(ControladorConfiguracion.ERROR_CAMBIO, comprobar(enviar("PUT", "/parametros/horario", HORARIO),
                500, false).get("mensaje").asText());
    }

    @Test
    @DisplayName("RT-13 · Posible fallo PX-1: POST de «Ecografia» es un duplicado")
    void posibleFalloPx1() throws Exception {
        arrancar(false);

        comprobar(enviar("POST", "/parametros/tipos-prueba", "{\"nombre\":\"Ecografia\",\"admiteSeguimiento\":true}"),
                400, false);
        assertEquals(TipoPrueba.POR_DEFECTO, parametros.buscarTiposPrueba());
    }

    @Test
    @DisplayName("RT-14 · Posible fallo PX-3: el alta rechaza «A/B»")
    void posibleFalloPx3() throws Exception {
        arrancar(false);

        comprobar(enviar("POST", "/parametros/tipos-prueba", "{\"nombre\":\"A/B\",\"admiteSeguimiento\":true}"),
                400, false);
        assertEquals(TipoPrueba.POR_DEFECTO, parametros.buscarTiposPrueba());
    }

    @Test
    @DisplayName("RT-14 (PX-3): cómo trata el servidor web «%2F» en la URL")
    void barraCodificadaEnLaUrl() throws Exception {
        arrancar(false);
        parametros.guardarTipoPrueba(new TipoPrueba("A/B", true, true));

        HttpResponse<String> respuesta = enviar("PUT", "/parametros/tipos-prueba/A%2FB",
                "{\"disponible\":false,\"admiteSeguimiento\":true}");

        // Comportamiento observado en la fase 3 (anexo C): Jetty acepta la barra codificada y Javalin la
        // descodifica en el parámetro, así que un tipo con «/» sí se puede modificar.
        assertEquals(200, respuesta.statusCode(), respuesta.body());
        assertTrue(parametros.buscarTiposPrueba().contains(new TipoPrueba("A/B", true, false)));
    }

    @Test
    @DisplayName("RT-15: un tipo dado de alta aparece en GET /pruebas-disponibles (CdU12)")
    void cdu12VeElAlta() throws Exception {
        arrancar(false);

        comprobar(enviar("POST", "/parametros/tipos-prueba", "{\"nombre\":\"Densitometría\",\"admiteSeguimiento\":true}"),
                200, true);

        HttpResponse<String> respuesta = enviar("GET", "/pruebas-disponibles", null);
        assertEquals(200, respuesta.statusCode(), respuesta.body());
        List<String> tipos = new ArrayList<>();
        json.readTree(respuesta.body()).forEach(tipo -> tipos.add(tipo.asText()));
        assertTrue(tipos.contains("Densitometría"), respuesta.body());
    }

    private void arrancar(boolean falla) {
        parametros = falla
                ? new ParametrosRepositorioEnMemoria() {
                    @Override
                    public synchronized Optional<HorarioCitacion> buscarHorario() {
                        throw new IllegalStateException("detalle interno");
                    }

                    @Override
                    public synchronized void guardarHorario(HorarioCitacion nuevo) {
                        throw new IllegalStateException("detalle interno");
                    }
                }
                : new ParametrosRepositorioEnMemoria();
        ServicioConfiguracionImpl configuracion = new ServicioConfiguracionImpl(parametros);
        app = Servidor.crear(
                new RutasSolicitudes(new ControladorSolicitudes(new ServicioSolicitudesImpl(
                        new SolicitudRepositorioEnMemoria(), new RegistroMedicosSimulado(),
                        Clock.systemDefaultZone(), configuracion))),
                new RutasConfiguracion(new ControladorConfiguracion(configuracion)));
        app.start(0);
    }

    private HttpResponse<String> enviar(String metodo, String ruta, String cuerpo) throws Exception {
        HttpRequest.Builder peticion = HttpRequest.newBuilder(URI.create("http://localhost:" + app.port() + ruta))
                .header("Content-Type", "application/json");
        peticion.method(metodo, cuerpo == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(cuerpo));
        return http.send(peticion.build(), HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode comprobar(HttpResponse<String> respuesta, int codigo, boolean correcto) throws Exception {
        assertEquals(codigo, respuesta.statusCode(), respuesta.body());
        JsonNode cuerpo = json.readTree(respuesta.body());
        assertEquals(correcto, cuerpo.get("correcto").asBoolean(), respuesta.body());
        return cuerpo;
    }

    private static List<String> nombres(JsonNode cuerpo) {
        List<String> nombres = new ArrayList<>();
        cuerpo.get("tiposPrueba").forEach(tipo -> nombres.add(tipo.get("nombre").asText()));
        return nombres;
    }
}
