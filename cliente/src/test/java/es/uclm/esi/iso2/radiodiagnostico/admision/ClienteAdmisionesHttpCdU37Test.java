package es.uclm.esi.iso2.radiodiagnostico.admision;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.cita.ErrorComunicacionException;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas del cliente HTTP del CdU37 diseñadas en {@code docs/testing/CdU37-diseno-pruebas.md}
 * (unidad HA). Se usa {@link HttpClientFalso}: no hay red.
 */
@DisplayName("CdU37 · Cliente HTTP de admisiones")
class ClienteAdmisionesHttpCdU37Test {

    private static final LocalDate DIA = LocalDate.of(2027, 3, 15);
    private static final String URL = "http://localhost:7070";
    private static final String ADMISION_JSON = "{\"idCita\":\"CITA-1\",\"dniPaciente\":\"12345678Z\","
            + "\"tipoPrueba\":\"Radiografía\",\"sala\":\"SALA-1\",\"fechaHoraCita\":\"2027-03-15T10:00:00\","
            + "\"fechaHoraLlegada\":\"2027-03-15T09:30:00\",\"numeroEpisodio\":\"EP-20270315-CITA-1\",\"campoNuevo\":1}";
    private static final String RESPUESTA_REGISTRO = "{\"correcto\":true,\"mensaje\":\"Admisión registrada\","
            + "\"admision\":" + ADMISION_JSON + ",\"admisiones\":[]}";
    private static final String RESPUESTA_CONSULTA = "{\"correcto\":true,\"mensaje\":\"1 admisión\","
            + "\"admision\":null,\"admisiones\":[" + ADMISION_JSON + "]}";
    private static final String RESPUESTA_ERROR = "{\"correcto\":false,\"mensaje\":\"La admisión ya está registrada.\","
            + "\"admision\":null,\"admisiones\":null}";
    private static final Admision ADMISION = new Admision("CITA-1", "12345678Z", "Radiografía", "SALA-1",
            LocalDateTime.of(2027, 3, 15, 10, 0), LocalDateTime.of(2027, 3, 15, 9, 30), "EP-20270315-CITA-1");

    @Nested
    @DisplayName("HA · Each use")
    class EachUse {

        @Test
        @DisplayName("HA-EU-01 · registrar hace POST /admisiones con la cita y el DNI en JSON y lee la admisión")
        void registrar() {
            HttpClientFalso http = new HttpClientFalso();
            http.cuerpo = RESPUESTA_REGISTRO;

            ResultadoAdmision resultado = new ClienteAdmisionesHttp(URL + "/", http)
                    .registrarAdmision("CITA-1", "12345678Z");

            assertEquals("POST", http.peticiones.get(0).method());
            assertEquals(URL + "/admisiones", http.peticiones.get(0).uri().toString());
            assertEquals("{\"idCita\":\"CITA-1\",\"dniPaciente\":\"12345678Z\"}", http.cuerpos.get(0));
            assertEquals("application/json", http.peticiones.get(0).headers().firstValue("Content-Type").orElse(""));
            assertTrue(resultado.correcto());
            assertEquals(ADMISION, resultado.admision());
        }

        @Test
        @DisplayName("HA-EU-02 · consultar hace GET /admisiones?fecha=aaaa-mm-dd y lee la lista")
        void consultar() {
            HttpClientFalso http = new HttpClientFalso();
            http.cuerpo = RESPUESTA_CONSULTA;

            ResultadoAdmision resultado = new ClienteAdmisionesHttp(URL, http).consultarAdmisiones(DIA);

            assertEquals("GET", http.peticiones.get(0).method());
            assertEquals(URL + "/admisiones?fecha=2027-03-15", http.peticiones.get(0).uri().toString());
            assertEquals(java.util.List.of(ADMISION), resultado.admisiones());
        }

        @ParameterizedTest(name = "{0} · código {1}")
        @CsvSource({ "HA-EU-03, 409", "HA-EU-04, 404", "HA-EU-05, 503", "HA-EU-06, 500" })
        @DisplayName("HA-EU · un rechazo del servidor llega como resultado no correcto con su mensaje")
        void rechazo(String id, int codigo) {
            HttpClientFalso http = new HttpClientFalso();
            http.codigo = codigo;
            http.cuerpo = RESPUESTA_ERROR;

            ResultadoAdmision resultado = new ClienteAdmisionesHttp(URL, http).registrarAdmision("CITA-1", "12345678Z");

            assertFalse(resultado.correcto(), id);
            assertEquals("La admisión ya está registrada.", resultado.mensaje(), id);
            assertTrue(resultado.admisiones().isEmpty(), id + ": admisiones null se convierte en lista vacía");
        }
    }

    @Nested
    @DisplayName("HA · Conjetura de errores")
    class ConjeturaErrores {

        @Test
        @DisplayName("HA-CE-01 · fallo de red → ErrorComunicacionException")
        void falloRed() {
            HttpClientFalso http = new HttpClientFalso();
            http.falloRed = new IOException("Conexión rechazada");
            assertThrows(ErrorComunicacionException.class,
                    () -> new ClienteAdmisionesHttp(URL, http).consultarAdmisiones(DIA));
        }

        @Test
        @DisplayName("HA-CE-02 · petición interrumpida → ErrorComunicacionException y el hilo queda interrumpido")
        void interrupcion() {
            HttpClientFalso http = new HttpClientFalso();
            http.interrupcion = new InterruptedException();
            assertThrows(ErrorComunicacionException.class,
                    () -> new ClienteAdmisionesHttp(URL, http).registrarAdmision("CITA-1", "12345678Z"));
            assertTrue(Thread.interrupted());
        }

        @ParameterizedTest(name = "{0} · cuerpo «{1}»")
        @CsvSource({ "HA-CE-03, ''", "HA-CE-04, null", "HA-CE-05, <html>Error</html>" })
        @DisplayName("HA-CE · respuesta vacía, null o que no es JSON → ErrorComunicacionException")
        void respuestaRara(String id, String cuerpo) {
            HttpClientFalso http = new HttpClientFalso();
            http.cuerpo = cuerpo;
            assertThrows(ErrorComunicacionException.class,
                    () -> new ClienteAdmisionesHttp(URL, http).consultarAdmisiones(DIA), id);
        }

        @Test
        @DisplayName("HA-CE-06 · URL del servidor sin http:// → ErrorComunicacionException sin enviar nada")
        void urlMala() {
            HttpClientFalso http = new HttpClientFalso();
            assertThrows(ErrorComunicacionException.class,
                    () -> new ClienteAdmisionesHttp("localhost 7070", http).consultarAdmisiones(DIA));
            assertTrue(http.peticiones.isEmpty());
        }

        @ParameterizedTest(name = "{0} · cita {1}, dni {2}")
        @CsvSource(value = { "HA-CE-07, NULL, 12345678Z", "HA-CE-08, CITA-1, NULL" }, nullValues = "NULL")
        @DisplayName("HA-CE · sin cita o sin DNI es un error de quien llama: IllegalArgumentException sin petición")
        void faltanDatos(String id, String cita, String dni) {
            HttpClientFalso http = new HttpClientFalso();
            assertThrows(IllegalArgumentException.class,
                    () -> new ClienteAdmisionesHttp(URL, http).registrarAdmision(cita, dni), id);
            assertTrue(http.peticiones.isEmpty(), id);
        }

        @Test
        @DisplayName("HA-CE-09 · consultar sin fecha → IllegalArgumentException sin petición")
        void sinFecha() {
            HttpClientFalso http = new HttpClientFalso();
            assertThrows(IllegalArgumentException.class, () -> new ClienteAdmisionesHttp(URL, http).consultarAdmisiones(null));
            assertTrue(http.peticiones.isEmpty());
        }
    }

    @Test
    @DisplayName("HA-CO-01 · la URL y el HttpClient son obligatorios; el constructor corto crea su propio cliente")
    void constructores() {
        assertThrows(NullPointerException.class, () -> new ClienteAdmisionesHttp(null));
        assertThrows(NullPointerException.class, () -> new ClienteAdmisionesHttp(URL, null));
        new ClienteAdmisionesHttp(URL);
    }
}
