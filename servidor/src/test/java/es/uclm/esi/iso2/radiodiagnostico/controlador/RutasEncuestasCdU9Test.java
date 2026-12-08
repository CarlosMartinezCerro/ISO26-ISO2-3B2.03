package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.Servidor;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.DatosEncuesta;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.DatosEncuestaInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.Encuesta;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.ServicioEncuestas;
import io.javalin.Javalin;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU9, unidad RE ({@code POST /citas/{idCita}/encuesta}) de {@link RutasEncuestas}, con el servidor arrancado
 * en un puerto libre y un servicio falso que rechaza las valoraciones fuera de 1..5 o ausentes.
 * Diseño: docs/testing/CdU9-diseno-pruebas.md.
 */
@DisplayName("CdU9 · RutasEncuestas")
class RutasEncuestasCdU9Test {

    private final HttpClient http = HttpClient.newHttpClient();
    private Javalin app;
    private String citaRecibida;
    private DatosEncuesta datosRecibidos;

    @BeforeEach
    void arrancar() {
        ServicioEncuestas servicio = new ServicioEncuestas() {
            @Override
            public Encuesta responder(String idCita, DatosEncuesta datos) {
                citaRecibida = idCita;
                datosRecibidos = datos;
                if (datos.atencion() == null || datos.atencion() < 1 || datos.atencion() > 5) {
                    throw new DatosEncuestaInvalidosException(
                            "La valoración de atención recibida debe estar entre 1 y 5.");
                }
                return new Encuesta("ENC-001", idCita, "12345678Z", datos.atencion(), 5, 5, 5, datos.comentario(),
                        LocalDateTime.of(2026, 12, 6, 10, 0));
            }
            @Override
            public java.util.List<es.uclm.esi.iso2.radiodiagnostico.estadisticas.PuntuacionMedico>
                    getPuntuacionesMedicos() {
                throw new UnsupportedOperationException();
            }
            @Override
            public es.uclm.esi.iso2.radiodiagnostico.estadisticas.PuntuacionMedia getPuntuacionMedia() {
                throw new UnsupportedOperationException();
            }
        };
        app = Servidor.crear(new RutasEncuestas(new ControladorEncuestas(servicio))).start(0);
    }

    @AfterEach
    void parar() {
        app.stop();
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("RE-EU-01 a RE-EU-09")
    @CsvSource(delimiter = '|', nullValues = "NULL", value = {
            "RE-EU-01 = RE-DC-01 | CIT-001 | {\"dniPaciente\":\"12345678Z\",\"atencion\":5,\"puntualidad\":4,\"instalaciones\":3,\"informacion\":2,\"comentario\":\"Bien\"} | 201 | (ENC-001) | 5",
            "RE-EU-02 | CIT-001 | {\"dniPaciente\":\"12345678Z\",\"atencion\":1} | 201 | \"correcto\":true | 1",
            "RE-EU-03 = RE-DC-02 | CIT-001 | {\"dniPaciente\":\"12345678Z\",\"atencion\":9} | 400 | entre 1 y 5 | 9",
            "RE-EU-04 | CIT-001 | {} | 400 | entre 1 y 5 | NULL",
            "RE-EU-05 = RE-DC-03 | CIT-001 | esto no es json | 400 | " + RutasEncuestas.PETICION_MAL_FORMADA + " | NULL",
            "RE-EU-06 | CIT-001 | '' | 400 | " + RutasEncuestas.PETICION_MAL_FORMADA + " | NULL",
            "RE-EU-07 | CIT-001 | null | 400 | " + RutasEncuestas.PETICION_MAL_FORMADA + " | NULL",
            "RE-EU-08 | CIT-001 | {\"atencion\":\"mucho\"} | 400 | " + RutasEncuestas.PETICION_MAL_FORMADA + " | NULL",
            "RE-EU-09 | CIT%20001 | {\"dniPaciente\":\"12345678Z\",\"atencion\":5} | 201 | \"correcto\":true | 5"})
    void responder(String id, String cita, String cuerpo, int codigo, String contiene, Integer atencionRecibida)
            throws Exception {
        HttpResponse<String> respuesta = post(cita, cuerpo);
        assertEquals(codigo, respuesta.statusCode(), id + ": " + respuesta.body());
        assertTrue(respuesta.body().contains(contiene), id + ": " + respuesta.body());
        assertEquals(atencionRecibida, datosRecibidos == null ? null : datosRecibidos.atencion(), id);
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("RE-CJ-01 y RE-CJ-02: valoraciones con decimales no son valoraciones")
    @CsvSource(delimiter = '|', value = {
            "RE-CJ-01 | {\"dniPaciente\":\"12345678Z\",\"atencion\":3.5}",
            "RE-CJ-02 | {\"dniPaciente\":\"12345678Z\",\"atencion\":5.9}"})
    void decimales(String id, String cuerpo) throws Exception {
        HttpResponse<String> respuesta = post("CIT-001", cuerpo);
        assertEquals(400, respuesta.statusCode(), id + ": " + respuesta.body());
        assertTrue(respuesta.body().contains(RutasEncuestas.PETICION_MAL_FORMADA), id + ": " + respuesta.body());
    }

    @Test
    @DisplayName("RE-CJ-03: la cita de la ruta llega decodificada al controlador")
    void citaConEspacio() throws Exception {
        post("CIT%20001", "{\"dniPaciente\":\"12345678Z\",\"atencion\":5}");
        assertEquals("CIT 001", citaRecibida);
    }

    @Test
    @DisplayName("RK-EU-01: sin controlador")
    void sinControlador() {
        assertThrows(NullPointerException.class, () -> new RutasEncuestas(null));
    }

    private HttpResponse<String> post(String cita, String cuerpo) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + app.port() + "/citas/" + cita + "/encuesta"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(cuerpo)).build(), HttpResponse.BodyHandlers.ofString());
    }
}
