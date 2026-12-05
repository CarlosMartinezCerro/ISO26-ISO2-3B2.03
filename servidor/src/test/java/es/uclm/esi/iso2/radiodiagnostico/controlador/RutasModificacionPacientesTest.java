package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.Servidor;
import es.uclm.esi.iso2.radiodiagnostico.paciente.Paciente;
import es.uclm.esi.iso2.radiodiagnostico.paciente.PacienteRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.paciente.ServicioModificacionPacientesImpl;
import io.javalin.Javalin;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** CdU23: prueba de integración de {@code GET} y {@code PUT /pacientes/{dni}}. */
class RutasModificacionPacientesTest {

    private static final Paciente ORIGINAL =
            new Paciente("12345678Z", "Ana", "Pérez Ruiz", LocalDate.of(1985, 3, 2), "600000000");

    private final HttpClient http = HttpClient.newHttpClient();
    private PacienteRepositorioEnMemoria pacientes;
    private Javalin app;

    @BeforeEach
    void arrancarServidor() {
        pacientes = new PacienteRepositorioEnMemoria();
        pacientes.guardar(ORIGINAL);
        app = Servidor.crear(new RutasModificacionPacientes(new ControladorModificacionPacientes(
                new ServicioModificacionPacientesImpl(pacientes)))).start(0);
    }

    @AfterEach
    void pararServidor() {
        app.stop();
    }

    @Test
    void consultarPacienteExistenteDevuelve200ConSusDatos() throws Exception {
        HttpResponse<String> respuesta = enviar("GET", "12345678Z", null);

        assertEquals(200, respuesta.statusCode());
        assertTrue(respuesta.body().contains("\"nombre\":\"Ana\""));
        assertTrue(respuesta.body().contains("\"fechaNacimiento\":\"1985-03-02\""));
    }

    @Test
    void consultarPacienteInexistenteDevuelve404() throws Exception {
        HttpResponse<String> respuesta = enviar("GET", "00000000T", null);

        assertEquals(404, respuesta.statusCode());
        assertTrue(respuesta.body().contains("\"noEncontrado\":true"));
    }

    @Test
    void modificarDevuelve200YGuardaLosCambios() throws Exception {
        HttpResponse<String> respuesta = enviar("PUT", "12345678Z",
                "{\"nombre\":\"Lucía\",\"apellidos\":\"García López\",\"fechaNacimiento\":\"1990-05-10\","
                        + "\"telefono\":\"600111222\"}");

        assertEquals(200, respuesta.statusCode());
        assertEquals(new Paciente("12345678Z", "Lucía", "García López", LocalDate.of(1990, 5, 10), "600111222"),
                pacientes.buscarPorDni("12345678Z").orElseThrow());
    }

    @Test
    void modificarConDatosNoValidosDevuelve400SinCambios() throws Exception {
        HttpResponse<String> respuesta = enviar("PUT", "12345678Z",
                "{\"nombre\":\"\",\"apellidos\":\"García López\",\"fechaNacimiento\":\"1990-05-10\"}");

        assertEquals(400, respuesta.statusCode());
        assertEquals(ORIGINAL, pacientes.buscarPorDni("12345678Z").orElseThrow());
    }

    @Test
    void modificarPacienteInexistenteDevuelve404() throws Exception {
        HttpResponse<String> respuesta = enviar("PUT", "00000000T",
                "{\"nombre\":\"Lucía\",\"apellidos\":\"García López\",\"fechaNacimiento\":\"1990-05-10\"}");

        assertEquals(404, respuesta.statusCode());
    }

    @Test
    void cuerpoMalFormadoDevuelve400() throws Exception {
        HttpResponse<String> respuesta = enviar("PUT", "12345678Z", "esto no es json");

        assertEquals(400, respuesta.statusCode());
        assertTrue(respuesta.body().contains(RutasModificacionPacientes.PETICION_MAL_FORMADA));
    }

    @Test
    void cuerpoNullDevuelve400() throws Exception {
        HttpResponse<String> respuesta = enviar("PUT", "12345678Z", "null");

        assertEquals(400, respuesta.statusCode());
        assertTrue(respuesta.body().contains(RutasModificacionPacientes.PETICION_MAL_FORMADA));
    }

    private HttpResponse<String> enviar(String metodo, String dni, String cuerpo)
            throws IOException, InterruptedException {
        HttpRequest.Builder peticion = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + app.port() + "/pacientes/" + dni))
                .header("Content-Type", "application/json");
        peticion = cuerpo == null ? peticion.GET()
                : peticion.method(metodo, HttpRequest.BodyPublishers.ofString(cuerpo));
        return http.send(peticion.build(), HttpResponse.BodyHandlers.ofString());
    }
}
