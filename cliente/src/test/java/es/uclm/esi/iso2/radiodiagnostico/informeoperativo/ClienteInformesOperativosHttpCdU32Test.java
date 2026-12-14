package es.uclm.esi.iso2.radiodiagnostico.informeoperativo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** CdU32, unidad HI ({@link ClienteInformesOperativosHttp}), con un {@code HttpClient} falso sin red. */
@DisplayName("CdU32 · ClienteInformesOperativosHttp")
class ClienteInformesOperativosHttpCdU32Test {

    private static final String URL = "http://servidor:7070";
    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 31);
    private static final String CUERPO_OK = "{\"correcto\":true,\"mensaje\":\"Hecho.\",\"informe\":{"
            + "\"desde\":\"2026-12-01\",\"hasta\":\"2026-12-31\",\"agendas\":[{\"dniMedico\":\"11111111H\","
            + "\"fecha\":\"2026-12-01\",\"sala\":\"S1\",\"horaInicio\":\"09:00:00\",\"horaFin\":\"11:00\","
            + "\"huecos\":4,\"ocupados\":1,\"porcentaje\":25.0}],\"huecos\":4,\"huecosOcupados\":1,"
            + "\"porcentajeOcupacion\":25.0,\"espera\":{\"citas\":1,\"sinFecha\":0,\"mediaDias\":10.0,"
            + "\"minimoDias\":10,\"maximoDias\":10},\"citas\":2,\"cancelaciones\":1,"
            + "\"porcentajeCancelaciones\":50.0,\"motivos\":[{\"motivo\":\"Paciente enfermo\",\"veces\":1}],"
            + "\"campoNuevo\":true}}";

    private final HttpClientFalsoCdU32 http = new HttpClientFalsoCdU32();
    private final ClienteInformesOperativosHttp cliente = new ClienteInformesOperativosHttp(URL, http);

    @AfterEach
    void limpiarInterrupcion() {
        Thread.interrupted();
    }

    @Test
    @DisplayName("HI-EU-01: GET a /informes-operativos con las dos fechas y lee el informe completo")
    void generarCorrecto() {
        http.cuerpo = CUERPO_OK;

        ResultadoInformeOperativo resultado = cliente.generar(DESDE, HASTA);

        assertEquals("GET", http.peticiones.get(0).method());
        assertEquals(URL + "/informes-operativos?desde=2026-12-01&hasta=2026-12-31",
                http.peticiones.get(0).uri().toString());
        assertTrue(resultado.correcto());
        InformeOperativo informe = resultado.informe();
        assertEquals(DESDE, informe.desde());
        assertEquals(new OcupacionAgenda("11111111H", DESDE, "S1", LocalTime.of(9, 0), LocalTime.of(11, 0), 4, 1,
                25.0), informe.agendas().get(0));
        assertEquals(new TiempoEspera(1, 0, 10.0, 10, 10), informe.espera());
        assertEquals(List.of(new MotivoCancelacion("Paciente enfermo", 1)), informe.motivos());
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("HI-EU-02 y HI-EU-03: los errores del servidor llegan como resultado, sin informe")
    @CsvSource({"HI-EU-02, 400", "HI-EU-03, 500"})
    void erroresDelServidor(String id, int codigo) {
        http.codigo = codigo;
        http.cuerpo = "{\"correcto\":false,\"mensaje\":\"No se pudo.\",\"informe\":null}";

        ResultadoInformeOperativo resultado = cliente.generar(DESDE, HASTA);

        assertFalse(resultado.correcto(), id);
        assertEquals("No se pudo.", resultado.mensaje(), id);
        assertNull(resultado.informe(), id);
    }

    @Test
    @DisplayName("HI-VL-01: periodo de un solo día")
    void unDia() {
        http.cuerpo = CUERPO_OK;

        cliente.generar(DESDE, DESDE);

        assertEquals(URL + "/informes-operativos?desde=2026-12-01&hasta=2026-12-01",
                http.peticiones.get(0).uri().toString());
    }

    @Test
    @DisplayName("HI-CE-01: sin fechas no se envía nada")
    void sinFechas() {
        assertThrows(IllegalArgumentException.class, () -> cliente.generar(null, HASTA));
        assertThrows(IllegalArgumentException.class, () -> cliente.generar(DESDE, null));
        assertTrue(http.peticiones.isEmpty());
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("HI-CE-02 a HI-CE-04: respuesta vacía, \"null\" o que no es JSON")
    @CsvSource(delimiter = '|', value = {"HI-CE-02 | ''", "HI-CE-03 | null", "HI-CE-04 | <html>Error</html>"})
    void respuestaInvalida(String id, String cuerpo) {
        http.cuerpo = cuerpo;

        assertThrows(ErrorComunicacionException.class, () -> cliente.generar(DESDE, HASTA), id);
    }

    @Test
    @DisplayName("HI-CE-05: sin red")
    void sinRed() {
        http.falloRed = new IOException("Conexión rechazada");

        assertThrows(ErrorComunicacionException.class, () -> cliente.generar(DESDE, HASTA));
    }

    @Test
    @DisplayName("HI-CE-06: si se interrumpe, se avisa y el hilo sigue marcado como interrumpido")
    void interrupcion() {
        http.interrupcion = new InterruptedException();

        assertThrows(ErrorComunicacionException.class, () -> cliente.generar(DESDE, HASTA));
        assertTrue(Thread.currentThread().isInterrupted());
    }

    @Test
    @DisplayName("HI-CE-07: URL del servidor mal escrita o con barras finales")
    void url() {
        assertThrows(ErrorComunicacionException.class,
                () -> new ClienteInformesOperativosHttp("servidor sin esquema", http).generar(DESDE, HASTA));
        assertTrue(http.peticiones.isEmpty());

        http.cuerpo = CUERPO_OK;
        new ClienteInformesOperativosHttp(URL + "//", http).generar(DESDE, HASTA);
        assertTrue(http.peticiones.get(0).uri().toString().startsWith(URL + "/informes-operativos?"));
    }

    @Test
    @DisplayName("HI-CE-08: constructores sin URL o sin cliente HTTP")
    void constructores() {
        assertThrows(NullPointerException.class, () -> new ClienteInformesOperativosHttp(null, http));
        assertThrows(NullPointerException.class, () -> new ClienteInformesOperativosHttp(URL, null));
    }
}
