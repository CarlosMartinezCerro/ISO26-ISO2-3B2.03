package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.Servidor;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.incidencia.IncidenciaRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.incidencia.ServicioIncidenciasImpl;
import es.uclm.esi.iso2.radiodiagnostico.paciente.Paciente;
import es.uclm.esi.iso2.radiodiagnostico.paciente.PacienteRepositorioEnMemoria;
import io.javalin.Javalin;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** CdU8 · integración: prueba la API REST de extremo a extremo, con el servidor arrancado en un puerto libre. */
@DisplayName("CdU8 · RutasIncidencias (integración HTTP)")
class RutasIncidenciasCdU8Test {

    private static final String RUTA = "/pacientes/12345678Z/incidencias";

    private final HttpClient http = HttpClient.newHttpClient();
    private Javalin app;

    @BeforeEach
    void arrancarServidor() {
        PacienteRepositorioEnMemoria pacientes = new PacienteRepositorioEnMemoria();
        pacientes.guardar(new Paciente("12345678Z", "Ana", "Ficticia", LocalDate.of(1990, 1, 1), "600000000"));
        app = Servidor.crear(new RutasIncidencias(new ControladorIncidencias(new ServicioIncidenciasImpl(
                new IncidenciaRepositorioEnMemoria(), pacientes, new CitaRepositorioEnMemoria())))).start(0);
    }

    @AfterEach
    void pararServidor() {
        app.stop();
    }

    @Test
    @DisplayName("RI-EU-01 · comunicar y consultar devuelven 200")
    void comunicarYConsultarDevuelven200() throws Exception {
        HttpResponse<String> comunicar = enviar("POST", RUTA,
                "{\"tipo\":\"PRUEBA\",\"descripcion\":\"No me dieron la preparación\"}");
        HttpResponse<String> consultar = enviar("GET", RUTA, null);

        assertEquals(200, comunicar.statusCode());
        assertTrue(comunicar.body().contains("INC-1"));
        assertEquals(200, consultar.statusCode());
        assertTrue(consultar.body().contains("No me dieron la preparación"));
        assertTrue(consultar.body().contains("\"estado\":\"ABIERTA\""));
    }

    @Test
    @DisplayName("RI-EU-02 · paciente o cita inexistentes devuelven 404")
    void pacienteOCitaInexistentesDevuelven404() throws Exception {
        assertEquals(404, enviar("GET", "/pacientes/87654321X/incidencias", null).statusCode());
        assertEquals(404, enviar("POST", RUTA,
                "{\"tipo\":\"CITA\",\"descripcion\":\"Texto\",\"idCita\":\"CITA-9\"}").statusCode());
    }

    @Test
    @DisplayName("RI-EU-03 · datos incorrectos o cuerpo mal formado devuelven 400")
    void datosIncorrectosOCuerpoMalFormadoDevuelven400() throws Exception {
        assertEquals(400, enviar("POST", RUTA, "{\"tipo\":\"QUEJA\",\"descripcion\":\"Texto\"}").statusCode());
        HttpResponse<String> malFormado = enviar("POST", RUTA, "{esto no es json");
        assertEquals(400, malFormado.statusCode());
        assertTrue(malFormado.body().contains(RutasIncidencias.PETICION_MAL_FORMADA));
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
