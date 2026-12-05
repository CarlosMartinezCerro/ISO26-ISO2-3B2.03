package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.Servidor;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.CanalNotificacion;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.Notificacion;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.NotificacionInvalidaException;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.ServicioNotificacionInforme;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.TipoNotificacion;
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
 * CdU7, unidad RT ({@code POST /informes/{idInforme}/notificaciones}) de {@link RutasNotificacionInforme},
 * con el servidor arrancado en un puerto libre y un servicio falso. Diseño: docs/testing/CdU7-diseno-pruebas.md.
 */
@DisplayName("CdU7 · RutasNotificacionInforme")
class RutasNotificacionInformeCdU7Test {

    private final HttpClient http = HttpClient.newHttpClient();
    private Javalin app;
    private Long idRecibido;
    private CanalNotificacion canalRecibido;

    @BeforeEach
    void arrancar() {
        ServicioNotificacionInforme servicio = (id, canal) -> {
            idRecibido = id;
            canalRecibido = canal;
            if (id == 666) {
                throw new IllegalArgumentException("no previsto");
            }
            if (canal == null) {
                throw new NotificacionInvalidaException("El campo canal es obligatorio.");
            }
            return new Notificacion("NOT-001", "12345678Z", TipoNotificacion.INFORME, canal,
                    canal == CanalNotificacion.SMS ? "600111222" : "12345678Z", "Informe disponible", "M",
                    LocalDateTime.of(2026, 12, 3, 9, 0));
        };
        app = Servidor.crear(new RutasNotificacionInforme(new ControladorNotificacionInforme(servicio))).start(0);
    }

    @AfterEach
    void parar() {
        app.stop();
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("RT-EU-01 a RT-EU-13")
    @CsvSource(delimiter = '|', nullValues = "NULL", value = {
            "RT-EU-01 = RT-DC-01 | 7 | {\"canal\":\"SMS\"} | 201 | \"correcto\":true | 7 | SMS",
            "RT-EU-02 | 7 | {\"canal\":\"APLICACION\"} | 201 | en su aplicación | 7 | APLICACION",
            "RT-EU-03 | 9223372036854775807 | {\"canal\":\"SMS\"} | 201 | del informe 9223372036854775807 | 9223372036854775807 | SMS",
            "RT-EU-04 = RT-DC-02 | abc | {\"canal\":\"SMS\"} | 400 | " + RutasNotificacionInforme.INFORME_NO_VALIDO + " | NULL | NULL",
            "RT-EU-05 | 9223372036854775808 | {\"canal\":\"SMS\"} | 400 | " + RutasNotificacionInforme.INFORME_NO_VALIDO + " | NULL | NULL",
            "RT-EU-06 | 7.5 | {\"canal\":\"SMS\"} | 400 | " + RutasNotificacionInforme.INFORME_NO_VALIDO + " | NULL | NULL",
            "RT-EU-07 | -1 | {\"canal\":\"SMS\"} | 201 | del informe -1 | -1 | SMS",
            "RT-EU-08 = RT-DC-03 | 7 | esto no es json | 400 | " + RutasNotificacionInforme.PETICION_MAL_FORMADA + " | NULL | NULL",
            "RT-EU-09 | 7 | {\"canal\":\"FAX\"} | 400 | " + RutasNotificacionInforme.PETICION_MAL_FORMADA + " | NULL | NULL",
            "RT-EU-10 | 7 | {} | 400 | El campo canal es obligatorio. | 7 | NULL",
            "RT-EU-11 | 7 | null | 400 | " + RutasNotificacionInforme.PETICION_MAL_FORMADA + " | NULL | NULL",
            "RT-EU-12 | 7 | {\"canal\":null} | 400 | El campo canal es obligatorio. | 7 | NULL",
            "RT-EU-13 | 7 | '' | 400 | " + RutasNotificacionInforme.PETICION_MAL_FORMADA + " | NULL | NULL"})
    void notificar(String id, String informe, String cuerpo, int codigo, String contiene, Long idEsperado,
                   CanalNotificacion canalEsperado) throws Exception {
        HttpResponse<String> respuesta = post(informe, cuerpo);
        assertEquals(codigo, respuesta.statusCode(), id + ": " + respuesta.body());
        assertTrue(respuesta.body().contains(contiene), id + ": " + respuesta.body());
        assertEquals(idEsperado, idRecibido, id + ": informe que llega al controlador");
        assertEquals(canalEsperado, canalRecibido, id + ": canal que llega al controlador");
    }

    @Test
    @DisplayName("RT-CJ-01: canal en minúsculas no es un canal (mal formada)")
    void canalEnMinusculas() throws Exception {
        HttpResponse<String> respuesta = post("7", "{\"canal\":\"sms\"}");
        assertEquals(400, respuesta.statusCode());
        assertTrue(respuesta.body().contains(RutasNotificacionInforme.PETICION_MAL_FORMADA));
    }

    @Test
    @DisplayName("RT-CJ-02: un fallo no previsto devuelve 500")
    void falloNoPrevisto() throws Exception {
        assertEquals(500, post("666", "{\"canal\":\"SMS\"}").statusCode());
    }

    @Test
    @DisplayName("RT-CJ-03: GET sobre la ruta no está permitido")
    void get() throws Exception {
        HttpResponse<String> respuesta = http.send(HttpRequest.newBuilder(
                URI.create("http://localhost:" + app.port() + "/informes/7/notificaciones")).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertTrue(respuesta.statusCode() == 404 || respuesta.statusCode() == 405, "" + respuesta.statusCode());
    }

    @Test
    @DisplayName("RK-EU-01: sin controlador")
    void sinControlador() {
        org.junit.jupiter.api.Assertions.assertThrows(NullPointerException.class,
                () -> new RutasNotificacionInforme(null));
    }

    private HttpResponse<String> post(String informe, String cuerpo) throws Exception {
        return http.send(HttpRequest.newBuilder(
                        URI.create("http://localhost:" + app.port() + "/informes/" + informe + "/notificaciones"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(cuerpo)).build(), HttpResponse.BodyHandlers.ofString());
    }
}
