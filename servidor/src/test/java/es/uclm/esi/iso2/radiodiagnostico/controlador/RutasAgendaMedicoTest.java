package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.Servidor;
import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaMedicoRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioAgendaMedicoImpl;
import es.uclm.esi.iso2.radiodiagnostico.prueba.RegistroMedicosSimulado;
import io.javalin.Javalin;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Prueba la API REST del CdU28 de extremo a extremo, con el servidor arrancado en un puerto libre. */
class RutasAgendaMedicoTest {

    private static final String RUTA = "/medicos/00000001R/agenda/2099-11-20";

    private final HttpClient http = HttpClient.newHttpClient();
    private AgendaMedicoRepositorioEnMemoria agendas;
    private Javalin app;

    @BeforeEach
    void arrancarServidor() {
        agendas = new AgendaMedicoRepositorioEnMemoria();
        CitaRepositorioEnMemoria citas = new CitaRepositorioEnMemoria();
        citas.guardar(new Cita("CITA-SOL-001", "SOL-001", "FICTICIO-001", "Radiografía",
                LocalDateTime.of(2099, 11, 20, 9, 30), "SALA-RX-1", EstadoCita.ASIGNADA));
        app = Servidor.crear(new RutasAgendaMedico(new ControladorAgendaMedico(
                new ServicioAgendaMedicoImpl(agendas, citas, new RegistroMedicosSimulado())))).start(0);
    }

    @AfterEach
    void pararServidor() {
        app.stop();
    }

    @Test
    void guardarYConsultarDevuelven200ConLaCita() throws Exception {
        HttpResponse<String> guardar = enviar("PUT", RUTA,
                "{\"horaInicio\":\"09:00\",\"horaFin\":\"14:00\",\"sala\":\"SALA-RX-1\"}");
        HttpResponse<String> consultar = enviar("GET", RUTA, null);

        assertEquals(200, guardar.statusCode());
        assertEquals(200, consultar.statusCode());
        assertTrue(consultar.body().contains("\"correcto\":true"));
        assertTrue(consultar.body().contains("CITA-SOL-001"));
        assertTrue(consultar.body().contains("\"horaInicio\":\"09:00:00\""));
    }

    @Test
    void cerrarConCitaDevuelve409YCerrarSinAgendaDevuelve404() throws Exception {
        enviar("PUT", RUTA, "{\"horaInicio\":\"09:00\",\"horaFin\":\"14:00\",\"sala\":\"SALA-RX-1\"}");

        assertEquals(409, enviar("DELETE", RUTA, null).statusCode());
        assertEquals(404, enviar("DELETE", "/medicos/00000001R/agenda/2099-11-21", null).statusCode());
    }

    @Test
    void medicoNoRegistradoDevuelve403() throws Exception {
        assertEquals(403, enviar("GET", "/medicos/12345678Z/agenda/2099-11-20", null).statusCode());
    }

    @Test
    void cuerpoMalFormadoOFechaIncorrectaDevuelven400() throws Exception {
        HttpResponse<String> malFormado = enviar("PUT", RUTA, "{esto no es json");

        assertEquals(400, malFormado.statusCode());
        assertTrue(malFormado.body().contains(RutasAgendaMedico.PETICION_MAL_FORMADA));
        assertEquals(400, enviar("GET", "/medicos/00000001R/agenda/20-11-2099", null).statusCode());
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
