package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.Servidor;
import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaMedico;
import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaMedicoRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.BloqueoHuecoRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioHuecosAgendaImpl;
import es.uclm.esi.iso2.radiodiagnostico.prueba.RegistroMedicosSimulado;
import io.javalin.Javalin;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** CdU31 · integración (unidad RH): la API REST de extremo a extremo, con el servidor en un puerto libre. */
@DisplayName("CdU31 · RutasHuecosAgenda (integración HTTP)")
class RutasHuecosAgendaCdU31Test {

    /** Dentro de un año, para que la fecha nunca sea pasada. */
    private static final LocalDate DIA = LocalDate.now().plusYears(1);
    private static final String HUECOS = "/medicos/00000001R/agenda/" + DIA + "/huecos";

    private final HttpClient http = HttpClient.newHttpClient();
    private Javalin app;

    @BeforeEach
    void arrancarServidor() {
        AgendaMedicoRepositorioEnMemoria agendas = new AgendaMedicoRepositorioEnMemoria();
        agendas.guardar(new AgendaMedico("00000001R", DIA, LocalTime.of(9, 0), LocalTime.of(10, 0), "SALA-1"));
        app = Servidor.crear(new RutasHuecosAgenda(new ControladorHuecosAgenda(new ServicioHuecosAgendaImpl(
                agendas, new CitaRepositorioEnMemoria(), new BloqueoHuecoRepositorioEnMemoria(),
                new RegistroMedicosSimulado())))).start(0);
    }

    @AfterEach
    void pararServidor() {
        app.stop();
    }

    @Test
    @DisplayName("RH-EU-01 · consultar, bloquear y desbloquear devuelven 200 con los huecos en JSON")
    void cicloCompleto() throws Exception {
        HttpResponse<String> consultar = enviar("GET", HUECOS, null);
        HttpResponse<String> bloquear = enviar("POST", HUECOS + "/09:30/bloqueo", "{\"motivo\":\"Avería\"}");
        HttpResponse<String> desbloquear = enviar("DELETE", HUECOS + "/09:30/bloqueo", null);

        assertEquals(200, consultar.statusCode());
        assertTrue(consultar.body().contains("\"horaInicio\":\"09:00:00\""), consultar.body());
        assertTrue(consultar.body().contains("\"estado\":\"LIBRE\""), consultar.body());
        assertEquals(200, bloquear.statusCode());
        assertTrue(bloquear.body().contains("\"estado\":\"BLOQUEADO\""), bloquear.body());
        assertTrue(bloquear.body().contains("\"motivo\":\"Avería\""), bloquear.body());
        assertEquals(200, desbloquear.statusCode());
        assertTrue(!desbloquear.body().contains("BLOQUEADO"), desbloquear.body());
    }

    @Test
    @DisplayName("RH-EU-02 · sin agenda → 404; no médico → 403; hueco no bloqueado → 409")
    void errores() throws Exception {
        assertEquals(404, enviar("GET", "/medicos/00000001R/agenda/" + DIA.plusDays(1) + "/huecos", null)
                .statusCode());
        assertEquals(403, enviar("GET", "/medicos/12345678Z/agenda/" + DIA + "/huecos", null).statusCode());
        assertEquals(409, enviar("DELETE", HUECOS + "/09:00/bloqueo", null).statusCode());
    }

    @Test
    @DisplayName("RH-EU-03 · cuerpo que no es JSON → 400 con el mensaje de petición mal formada")
    void cuerpoMalFormado() throws Exception {
        HttpResponse<String> respuesta = enviar("POST", HUECOS + "/09:00/bloqueo", "{esto no es json");

        assertEquals(400, respuesta.statusCode());
        assertTrue(respuesta.body().contains(RutasHuecosAgenda.PETICION_MAL_FORMADA));
    }

    private HttpResponse<String> enviar(String metodo, String ruta, String cuerpo) throws Exception {
        HttpRequest peticion = HttpRequest.newBuilder(URI.create("http://localhost:" + app.port() + ruta))
                .header("Content-Type", "application/json")
                .method(metodo, cuerpo == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(cuerpo))
                .build();
        return http.send(peticion, HttpResponse.BodyHandlers.ofString());
    }
}
