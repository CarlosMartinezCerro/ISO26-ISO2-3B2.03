package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.Servidor;
import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoReprogramableException;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoNotificacionReprogramacion;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoReprogramacionConNotificacion;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioReprogramacionCitas;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.CanalNotificacion;
import io.javalin.Javalin;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("CdU6 · Ruta de reprogramación con notificación")
class RutasReprogramacionCitasCdU6Test {

    private static final LocalDateTime FECHA = LocalDateTime.of(2027, 2, 1, 10, 0);
    private final HttpClient http = HttpClient.newHttpClient();
    private Javalin app;
    private CanalNotificacion canalRecibido;
    private boolean citaRechazada;
    private boolean persistenciaFalla;

    @BeforeEach
    void arrancar() {
        ServicioReprogramacionCitas servicio = new ServicioReprogramacionCitas() {
            @Override
            public List<Cita> buscarCitas(String idCitaODni) {
                return List.of();
            }

            @Override
            public Cita reprogramar(String idCita, LocalDateTime nuevaFechaHora, String motivo) {
                throw new UnsupportedOperationException("Se debe usar el flujo CdU6");
            }

            @Override
            public ResultadoReprogramacionConNotificacion reprogramarYNotificar(
                    String idCita, LocalDateTime nuevaFechaHora, String motivo, CanalNotificacion canal) {
                canalRecibido = canal;
                if (persistenciaFalla) {
                    throw new IllegalStateException("detalle interno de persistencia");
                }
                if (citaRechazada) {
                    throw new CitaNoReprogramableException("La cita no se puede reprogramar.");
                }
                Cita cita = new Cita(idCita, "SOL-FICTICIA", "FICTICIO-006", "TAC", FECHA,
                        "SALA-FICTICIA", EstadoCita.ASIGNADA);
                return new ResultadoReprogramacionConNotificacion(cita,
                        EstadoNotificacionReprogramacion.NO_CONFIRMADA,
                        "No se pudo confirmar ni registrar la notificación.");
            }
        };
        app = Servidor.crear(new RutasReprogramacionCitas(
                new ControladorReprogramacionCitas(servicio))).start(0);
    }

    @AfterEach
    void parar() {
        app.stop();
    }

    @Test
    @DisplayName("CdU6-RT-01: aplicación viaja en el cuerpo y el resultado parcial conserva HTTP 200")
    void notificacionNoConfirmadaEsResultadoParcial() throws Exception {
        HttpResponse<String> respuesta = post("{\"nuevaFechaHora\":\"2027-02-01T10:00:00\","
                + "\"motivo\":\"Avería\",\"canal\":\"APLICACION\"}");

        assertEquals(200, respuesta.statusCode());
        assertEquals(CanalNotificacion.APLICACION, canalRecibido);
        assertTrue(respuesta.body().contains("\"correcto\":true"));
        assertTrue(respuesta.body().contains("\"estadoNotificacion\":\"NO_CONFIRMADA\""));
        assertTrue(respuesta.body().contains("No se pudo confirmar ni registrar"));
    }

    @Test
    @DisplayName("CdU6-RT-02: canal inválido se rechaza como petición mal formada")
    void canalInvalidoSeRechaza() throws Exception {
        HttpResponse<String> respuesta = post("{\"nuevaFechaHora\":\"2027-02-01T10:00:00\","
                + "\"motivo\":\"Avería\",\"canal\":\"CORREO\"}");

        assertEquals(400, respuesta.statusCode());
        assertTrue(canalRecibido == null);
    }

    @Test
    @DisplayName("CdU6-RT-03: reprogramación rechazada conserva HTTP 400")
    void reprogramacionRechazada() throws Exception {
        citaRechazada = true;

        HttpResponse<String> respuesta = post("{\"nuevaFechaHora\":\"2027-02-01T10:00:00\","
                + "\"motivo\":\"Avería\",\"canal\":\"SMS\"}");

        assertEquals(400, respuesta.statusCode());
        assertTrue(respuesta.body().contains("\"correcto\":false"));
        assertTrue(respuesta.body().contains("\"estadoNotificacion\":\"NO_APLICA\""));
    }

    @Test
    @DisplayName("CdU6-RT-04: fallo de persistencia responde HTTP 500 y oculta el detalle interno")
    void falloPersistenciaEsErrorInterno() throws Exception {
        persistenciaFalla = true;

        HttpResponse<String> respuesta = post("{\"nuevaFechaHora\":\"2027-02-01T10:00:00\","
                + "\"motivo\":\"Avería\",\"canal\":\"SMS\"}");

        assertEquals(500, respuesta.statusCode());
        assertTrue(respuesta.body().contains("\"correcto\":false"));
        assertTrue(respuesta.body().contains(ControladorReprogramacionCitas.ERROR_GUARDAR_CITA));
        assertFalse(respuesta.body().contains("detalle interno de persistencia"));
        assertEquals(CanalNotificacion.SMS, canalRecibido);
    }

    private HttpResponse<String> post(String cuerpo) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(
                        "http://localhost:" + app.port() + "/citas/CITA-FICTICIA-006/reprogramacion"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(cuerpo))
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
