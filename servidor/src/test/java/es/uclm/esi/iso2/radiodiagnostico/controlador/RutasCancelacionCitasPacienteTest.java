package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.Servidor;
import es.uclm.esi.iso2.radiodiagnostico.cita.CancelacionRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioCancelacionCitasImpl;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioCancelacionCitasPacienteImpl;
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
import org.junit.jupiter.api.Test;

/** CdU4: prueba de integración de la ruta {@code POST /citas/{idCita}/cancelacion-paciente}. */
class RutasCancelacionCitasPacienteTest {

    private final HttpClient http = HttpClient.newHttpClient();
    private CitaRepositorioEnMemoria citas;
    private Javalin app;

    @BeforeEach
    void arrancarServidor() {
        citas = new CitaRepositorioEnMemoria();
        citas.guardar(new Cita("CITA-SOL-001", "SOL-001", "12345678Z", "Radiografía",
                LocalDateTime.of(2099, 11, 20, 9, 30), "SALA-RX-1", EstadoCita.ASIGNADA));
        app = Servidor.crear(new RutasCancelacionCitasPaciente(new ControladorCancelacionCitasPaciente(
                new ServicioCancelacionCitasPacienteImpl(citas, new ServicioCancelacionCitasImpl(citas,
                        new SolicitudRepositorioEnMemoria(), new CancelacionRepositorioEnMemoria()))))).start(0);
    }

    @AfterEach
    void pararServidor() {
        app.stop();
    }

    @Test
    void cancelacionCorrectaDevuelve200YCambiaElEstado() throws Exception {
        HttpResponse<String> respuesta = post("CITA-SOL-001",
                "{\"dniPaciente\":\"12345678Z\",\"motivo\":\"No puedo acudir\"}");

        assertEquals(200, respuesta.statusCode());
        assertTrue(respuesta.body().contains("\"correcto\":true"));
        assertEquals(EstadoCita.CANCELADA, citas.buscarPorId("CITA-SOL-001").orElseThrow().estado());
    }

    @Test
    void citaDeOtroPacienteDevuelve400SinCancelar() throws Exception {
        HttpResponse<String> respuesta = post("CITA-SOL-001",
                "{\"dniPaciente\":\"00000000T\",\"motivo\":\"No puedo acudir\"}");

        assertEquals(400, respuesta.statusCode());
        assertTrue(respuesta.body().contains("\"correcto\":false"));
        assertEquals(EstadoCita.ASIGNADA, citas.buscarPorId("CITA-SOL-001").orElseThrow().estado());
    }

    @Test
    void sinMotivoDevuelve400SinCancelar() throws Exception {
        HttpResponse<String> respuesta = post("CITA-SOL-001", "{\"dniPaciente\":\"12345678Z\"}");

        assertEquals(400, respuesta.statusCode());
        assertEquals(EstadoCita.ASIGNADA, citas.buscarPorId("CITA-SOL-001").orElseThrow().estado());
    }

    @Test
    void cuerpoMalFormadoDevuelve400() throws Exception {
        HttpResponse<String> respuesta = post("CITA-SOL-001", "esto no es json");

        assertEquals(400, respuesta.statusCode());
        assertTrue(respuesta.body().contains(RutasCancelacionCitasPaciente.PETICION_MAL_FORMADA));
    }

    @Test
    void cuerpoNullDevuelve400() throws Exception {
        HttpResponse<String> respuesta = post("CITA-SOL-001", "null");

        assertEquals(400, respuesta.statusCode());
        assertTrue(respuesta.body().contains(RutasCancelacionCitasPaciente.PETICION_MAL_FORMADA));
    }

    private HttpResponse<String> post(String idCita, String cuerpo)
            throws IOException, InterruptedException {
        HttpRequest peticion = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + app.port() + "/citas/" + idCita + "/cancelacion-paciente"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(cuerpo))
                .build();
        return http.send(peticion, HttpResponse.BodyHandlers.ofString());
    }
}
