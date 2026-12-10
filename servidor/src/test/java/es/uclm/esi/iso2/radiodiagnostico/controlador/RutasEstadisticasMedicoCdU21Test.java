package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.Servidor;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.DatosEstadisticasInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.EstadisticasSolicitudesMedico;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.ServicioEstadisticasMedico;
import io.javalin.Javalin;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU21, unidades RE ({@code GET /medicos/{dniMedico}/estadisticas}) y RF ({@code fecha}) de
 * {@link RutasEstadisticasMedico}, con el servidor arrancado en un puerto libre y un servicio falso que rechaza
 * el DNI {@code X}. Diseño: docs/testing/CdU21-diseno-pruebas.md.
 */
@DisplayName("CdU21 · RutasEstadisticasMedico")
class RutasEstadisticasMedicoCdU21Test {

    private final HttpClient http = HttpClient.newHttpClient();
    private Javalin app;
    private String recibido;

    @BeforeEach
    void arrancar() {
        ServicioEstadisticasMedico servicio = (dni, desde, hasta) -> {
            recibido = dni + ";" + desde + ";" + hasta;
            if ("X".equals(dni)) {
                throw new DatosEstadisticasInvalidosException("El DNI del médico es obligatorio.");
            }
            return new EstadisticasSolicitudesMedico(dni, desde, hasta == null ? LocalDate.of(2026, 12, 8) : hasta, 2,
                    1, 1, 0, 1, 7.5, 7, 8, Map.of("TAC", 1), Map.of("Sala 1", 1), 0, 2, 1, 50.0);
        };
        app = Servidor.crear(new RutasEstadisticasMedico(new ControladorEstadisticasMedico(servicio))).start(0);
    }

    @AfterEach
    void parar() {
        app.stop();
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("RE-EU-01 a RE-EU-10")
    @CsvSource(delimiter = '|', nullValues = "NULL", value = {
            "RE-EU-01 = RE-DC-01 | 00000001R?desde=2026-11-08&hasta=2026-11-28 | 200 | \"desde\":\"2026-11-08\" | 00000001R;2026-11-08;2026-11-28",
            "RE-EU-02 | 00000001R | 200 | \"esperaMediaDias\":7.5 | 00000001R;null;null",
            "RE-EU-03 | 00000001R?desde=2026-11-08 | 200 | \"adherenciaPorcentaje\":50.0 | 00000001R;2026-11-08;null",
            "RE-EU-04 | 00000001R?desde=&hasta= | 200 | \"correcto\":true | 00000001R;null;null",
            "RE-EU-05 = RE-DC-02 | X | 400 | El DNI del médico es obligatorio. | X;null;null",
            "RE-EU-06 = RE-DC-03 | 00000001R?desde=08/11/2026 | 400 | " + RutasEstadisticasMedico.FECHA_NO_VALIDA + " | NULL",
            "RE-EU-07 | 00000001R?hasta=2026-13-01 | 400 | " + RutasEstadisticasMedico.FECHA_NO_VALIDA + " | NULL",
            "RE-EU-08 | 00000001R?desde=2026-02-30 | 400 | " + RutasEstadisticasMedico.FECHA_NO_VALIDA + " | NULL",
            "RE-EU-09 | 00000001R?desde=ayer | 400 | " + RutasEstadisticasMedico.FECHA_NO_VALIDA + " | NULL",
            "RE-EU-10 | %2000000001r%20 | 200 | \"correcto\":true | ' 00000001r ;null;null'"})
    void consultar(String id, String ruta, int codigo, String contiene, String llegaAlServicio) throws Exception {
        HttpResponse<String> respuesta = get("/medicos/" + ruta.replace("?", "/estadisticas?")
                + (ruta.contains("?") ? "" : "/estadisticas"));
        assertEquals(codigo, respuesta.statusCode(), id + ": " + respuesta.body());
        assertTrue(respuesta.body().contains(contiene), id + ": " + respuesta.body());
        assertEquals(llegaAlServicio, recibido, id);
    }

    @Test
    @DisplayName("RE-CJ-01: año bisiesto (29/02/2028 sí existe; 29/02/2026 no)")
    void bisiesto() throws Exception {
        assertEquals(200, get("/medicos/00000001R/estadisticas?desde=2028-02-29").statusCode());
        assertEquals(400, get("/medicos/00000001R/estadisticas?desde=2026-02-29").statusCode());
    }

    @Test
    @DisplayName("RE-CJ-02: POST no está permitido")
    void post() throws Exception {
        HttpResponse<String> r = http.send(HttpRequest.newBuilder(URI.create(url("/medicos/00000001R/estadisticas")))
                .POST(HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString());
        assertTrue(r.statusCode() == 404 || r.statusCode() == 405, "" + r.statusCode());
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("RF-EU-01 a RF-EU-04: fecha")
    @CsvSource(delimiter = '|', nullValues = "NULL", value = {
            "RF-EU-01 | NULL | NULL", "RF-EU-02 | '' | NULL", "RF-EU-03 | '   ' | NULL",
            "RF-EU-04 | ' 2026-11-08 ' | 2026-11-08"})
    void fecha(String id, String texto, LocalDate esperada) {
        assertEquals(esperada, RutasEstadisticasMedico.fecha(texto), id);
    }

    @Test
    @DisplayName("RK-EU-01: sin controlador")
    void sinControlador() {
        assertThrows(NullPointerException.class, () -> new RutasEstadisticasMedico(null));
        assertNull(RutasEstadisticasMedico.fecha(null));
    }

    private String url(String ruta) {
        return "http://localhost:" + app.port() + ruta;
    }

    private HttpResponse<String> get(String ruta) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create(url(ruta))).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }
}
