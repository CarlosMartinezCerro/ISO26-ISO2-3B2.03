package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.Servidor;
import es.uclm.esi.iso2.radiodiagnostico.admision.AdmisionRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.admision.ServicioAdmisionImpl;
import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import es.uclm.esi.iso2.radiodiagnostico.paciente.Paciente;
import es.uclm.esi.iso2.radiodiagnostico.paciente.PacienteRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.sistemasexternos.SistemaAdmisionSimulado;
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

/** CdU37 · integración (unidad RA): la API REST de extremo a extremo, con el servidor en un puerto libre. */
@DisplayName("CdU37 · RutasAdmisiones (integración HTTP)")
class RutasAdmisionesCdU37Test {

    private static final LocalDate HOY = LocalDate.now();
    private static final String CUERPO = "{\"idCita\":\"CITA-1\",\"dniPaciente\":\"12345678Z\"}";

    private final HttpClient http = HttpClient.newHttpClient();
    private Javalin app;

    @BeforeEach
    void arrancarServidor() {
        CitaRepositorioEnMemoria citas = new CitaRepositorioEnMemoria();
        citas.guardar(new Cita("CITA-1", "SOL-1", "12345678Z", "Radiografía", HOY.atTime(LocalTime.NOON),
                "SALA-1", EstadoCita.ASIGNADA));
        PacienteRepositorioEnMemoria pacientes = new PacienteRepositorioEnMemoria();
        pacientes.guardar(new Paciente("12345678Z", "Paciente", "Ficticio", LocalDate.of(1990, 1, 1), "600000000"));
        app = Servidor.crear(new RutasAdmisiones(new ControladorAdmisiones(new ServicioAdmisionImpl(
                citas, pacientes, new AdmisionRepositorioEnMemoria(), new SistemaAdmisionSimulado())))).start(0);
    }

    @AfterEach
    void pararServidor() {
        app.stop();
    }

    @Test
    @DisplayName("RA-EU-01 · registrar → 200 con el episodio; consultar el día → 200 con esa admisión; repetir → 409")
    void cicloCompleto() throws Exception {
        HttpResponse<String> registrar = enviar("POST", "/admisiones", CUERPO);
        HttpResponse<String> consultar = enviar("GET", "/admisiones?fecha=" + HOY, null);
        HttpResponse<String> repetir = enviar("POST", "/admisiones", CUERPO);

        assertEquals(200, registrar.statusCode(), registrar.body());
        assertTrue(registrar.body().contains("\"numeroEpisodio\":\"EP-"), registrar.body());
        assertEquals(200, consultar.statusCode(), consultar.body());
        assertTrue(consultar.body().contains("\"idCita\":\"CITA-1\""), consultar.body());
        assertEquals(409, repetir.statusCode(), repetir.body());
    }

    @Test
    @DisplayName("RA-EU-02 · cita que no existe → 404; consulta sin fecha → 400")
    void errores() throws Exception {
        assertEquals(404, enviar("POST", "/admisiones",
                "{\"idCita\":\"CITA-9\",\"dniPaciente\":\"12345678Z\"}").statusCode());
        assertEquals(400, enviar("GET", "/admisiones", null).statusCode());
    }

    @Test
    @DisplayName("RA-EU-03 · cuerpo que no es JSON → 400 con el mensaje de petición mal formada")
    void cuerpoMalFormado() throws Exception {
        HttpResponse<String> respuesta = enviar("POST", "/admisiones", "{esto no es json");
        assertEquals(400, respuesta.statusCode());
        assertTrue(respuesta.body().contains(RutasAdmisiones.PETICION_MAL_FORMADA), respuesta.body());
    }

    private HttpResponse<String> enviar(String metodo, String ruta, String cuerpo) throws Exception {
        HttpRequest.Builder peticion = HttpRequest.newBuilder(URI.create("http://localhost:" + app.port() + ruta))
                .header("Content-Type", "application/json");
        peticion.method(metodo, cuerpo == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(cuerpo));
        return http.send(peticion.build(), HttpResponse.BodyHandlers.ofString());
    }
}
