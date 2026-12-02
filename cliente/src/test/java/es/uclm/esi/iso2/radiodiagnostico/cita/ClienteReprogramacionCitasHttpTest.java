package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Prueba el cliente HTTP contra un servidor falso del JDK que imita la API del CdU26. */
class ClienteReprogramacionCitasHttpTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 11, 20, 12, 0);
    private static final DatosReprogramacionCita DATOS =
            new DatosReprogramacionCita("CITA-SOL-001", FECHA, "Cambio de turno");

    private HttpServer servidor;
    private String rutaRecibida;
    private String metodoRecibido;
    private String cuerpoRecibido;
    private int codigoRespuesta;
    private String cuerpoRespuesta;

    @BeforeEach
    void arrancarServidorFalso() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        servidor.createContext("/citas", intercambio -> {
            metodoRecibido = intercambio.getRequestMethod();
            rutaRecibida = intercambio.getRequestURI().toString();
            cuerpoRecibido = new String(intercambio.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8);
            byte[] respuesta = cuerpoRespuesta.getBytes(StandardCharsets.UTF_8);
            intercambio.sendResponseHeaders(codigoRespuesta, respuesta.length);
            try (OutputStream salida = intercambio.getResponseBody()) {
                salida.write(respuesta);
            }
        });
        servidor.start();
    }

    @AfterEach
    void pararServidorFalso() {
        servidor.stop(0);
    }

    @Test
    void buscaCitasIgnorandoLosCamposQueNoUsa() {
        codigoRespuesta = 200;
        cuerpoRespuesta = "[{\"id\":\"CITA-SOL-001\",\"idSolicitud\":\"SOL-001\","
                + "\"dniPaciente\":\"FICTICIO-001\",\"tipoPrueba\":\"TAC\","
                + "\"fechaHora\":\"2026-11-20T12:00:00\",\"sala\":\"SALA-1\",\"estado\":\"ASIGNADA\","
                + "\"motivoCambio\":null,\"numReprogramaciones\":0}]";

        List<CitaPaciente> citas = cliente().buscarCitas("FICTICIO-001");

        assertEquals(List.of(new CitaPaciente("CITA-SOL-001", "SOL-001", "FICTICIO-001", "TAC",
                FECHA, "SALA-1", "ASIGNADA")), citas);
        assertEquals("GET", metodoRecibido);
        assertEquals("/citas/busqueda?texto=FICTICIO-001", rutaRecibida);
    }

    @Test
    void errorDelServidorAlBuscarEsErrorDeComunicacion() {
        codigoRespuesta = 500;
        cuerpoRespuesta = "{\"error\":\"No se pudieron consultar las citas.\"}";

        assertThrows(ErrorComunicacionException.class, () -> cliente().buscarCitas("FICTICIO-001"));
    }

    @Test
    void enviaLaReprogramacionALaRutaDeLaCita() {
        codigoRespuesta = 200;
        cuerpoRespuesta = "{\"correcto\":true,\"mensaje\":\"Cita reprogramada.\"}";

        ResultadoReprogramacion resultado = cliente().reprogramarCita(DATOS);

        assertEquals(new ResultadoReprogramacion(true, "Cita reprogramada."), resultado);
        assertEquals("POST", metodoRecibido);
        assertEquals("/citas/CITA-SOL-001/reprogramacion", rutaRecibida);
        assertEquals("{\"nuevaFechaHora\":\"2026-11-20T12:00:00\",\"motivo\":\"Cambio de turno\"}",
                cuerpoRecibido);
    }

    @Test
    void devuelveElRechazoDelServidor() {
        codigoRespuesta = 400;
        cuerpoRespuesta = "{\"correcto\":false,\"mensaje\":\"La sala ya está ocupada.\"}";

        assertEquals(new ResultadoReprogramacion(false, "La sala ya está ocupada."),
                cliente().reprogramarCita(DATOS));
    }

    @Test
    void codificaCaracteresEspeciales() {
        assertEquals("/citas/CITA%2F1%20A/reprogramacion",
                ClienteReprogramacionCitasHttp.rutaReprogramacion("CITA/1 A"));
        assertEquals("/citas/busqueda?texto=A%26B%20C", ClienteReprogramacionCitasHttp.rutaBusqueda("A&B C"));
    }

    @Test
    void servidorParadoEsErrorDeComunicacion() {
        String url = url();
        servidor.stop(0);
        ClienteReprogramacionCitasHttp cliente = new ClienteReprogramacionCitasHttp(url);

        assertThrows(ErrorComunicacionException.class, () -> cliente.reprogramarCita(DATOS));
        assertThrows(ErrorComunicacionException.class, () -> cliente.buscarCitas("FICTICIO-001"));
    }

    private ClienteReprogramacionCitasHttp cliente() {
        return new ClienteReprogramacionCitasHttp(url() + "/");
    }

    private String url() {
        return "http://localhost:" + servidor.getAddress().getPort();
    }
}
