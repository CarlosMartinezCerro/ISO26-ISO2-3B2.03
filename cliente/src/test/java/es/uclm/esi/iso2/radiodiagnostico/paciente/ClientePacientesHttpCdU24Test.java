package es.uclm.esi.iso2.radiodiagnostico.paciente;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU24 · ClientePacientesHttp")
class ClientePacientesHttpCdU24Test {

    private static final String URL = "http://localhost:7070";
    private final HttpClientFalsoCdU23 http = new HttpClientFalsoCdU23();

    @AfterEach
    void limpiarInterrupcion() {
        Thread.interrupted();
    }

    @Nested
    @DisplayName("CH · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CH-PW-01 a CH-PW-04 · DNI, status y cuerpo")
        @CsvFileSource(resources = "/cdu24/cliente-http-pairwise.csv", numLinesToSkip = 1)
        void bajaPairwise(String id, String codigoDni, int status, boolean correcto) {
            http.codigo = status;
            http.cuerpo = "{\"correcto\":" + correcto + ",\"mensaje\":\"resultado\"}";
            ClientePacientesHttp cliente = new ClientePacientesHttp(URL, http);
            String dni = codigoDni.equals("SIMPLE") ? "12345678Z" : "A B";

            assertEquals(new ResultadoBaja(correcto, "resultado"), cliente.darDeBaja(dni), id);
            assertEquals(1, http.peticiones.size(), id);
            assertEquals("DELETE", http.peticiones.getFirst().method(), id);
            String segmento = codigoDni.equals("SIMPLE") ? "12345678Z" : "A%20B";
            assertEquals(URI.create(URL + "/pacientes/" + segmento),
                    http.peticiones.getFirst().uri(), id);
            assertEquals("", http.cuerpos.getFirst(), id);
        }
    }

    @Nested
    @DisplayName("CH · Each use")
    class EachUse {

        @Test
        @DisplayName("CH-EU-02 · JSON de éxito con status 500 se devuelve")
        void statusNoSeValida() {
            http.codigo = 500;
            http.cuerpo = "{\"correcto\":true,\"mensaje\":\"ok\"}";

            assertEquals(new ResultadoBaja(true, "ok"),
                    new ClientePacientesHttp(URL, http).darDeBaja("12345678Z"));
        }

        @Test
        @DisplayName("CH-EU-05 · error de red se traduce")
        void errorRed() {
            http.falloRed = new IOException("sin conexión");

            assertThrows(ErrorComunicacionException.class,
                    () -> new ClientePacientesHttp(URL, http).darDeBaja("12345678Z"));
            assertEquals(1, http.peticiones.size());
        }

        @Test
        @DisplayName("CH-EU-06 · interrupción restaura el flag del hilo")
        void interrupcion() {
            http.interrupcion = new InterruptedException("interrumpida");

            assertThrows(ErrorComunicacionException.class,
                    () -> new ClientePacientesHttp(URL, http).darDeBaja("12345678Z"));
            assertTrue(Thread.currentThread().isInterrupted());
        }

        @Test
        @DisplayName("CH-EU-08 · URL y cliente HTTP son obligatorios")
        void dependenciasObligatorias() {
            assertThrows(NullPointerException.class, () -> new ClientePacientesHttp(null, http));
            assertThrows(NullPointerException.class, () -> new ClientePacientesHttp(URL, null));
        }
    }

    @Nested
    @DisplayName("CH · Valores límite")
    class ValoresLimite {

        @Test
        @DisplayName("CH-EU-07 · espacio en DNI se codifica como %20")
        void codificaDni() {
            http.cuerpo = "{\"correcto\":true,\"mensaje\":\"ok\"}";

            new ClientePacientesHttp(URL, http).darDeBaja("A B");

            assertEquals(URI.create(URL + "/pacientes/A%20B"), http.peticiones.getFirst().uri());
        }
    }

    @Nested
    @DisplayName("CH · Conjetura de errores")
    class ConjeturaErrores {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CH-EU-03 a CH-EU-04 · respuesta nula, vacía o mal formada")
        @CsvFileSource(resources = "/cdu24/cliente-http-errores.csv", numLinesToSkip = 1)
        void respuestaNoValida(String id, String cuerpo) {
            http.cuerpo = cuerpo;

            assertThrows(ErrorComunicacionException.class,
                    () -> new ClientePacientesHttp(URL, http).darDeBaja("12345678Z"), id);
        }

        @Test
        @DisplayName("CH-EU-01 · DNI nulo no genera petición")
        void dniNulo() {
            assertThrows(IllegalArgumentException.class,
                    () -> new ClientePacientesHttp(URL, http).darDeBaja(null));
            assertTrue(http.peticiones.isEmpty());
        }
    }

    @Nested
    @DisplayName("CH · MC/DC")
    class McDc {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CH-DC-01 a CH-DC-02 · resultado deserializado nulo")
        @CsvFileSource(resources = "/cdu24/cliente-http-nulo.csv", numLinesToSkip = 1)
        void resultadoNulo(String id, String cuerpo, boolean error) {
            http.cuerpo = cuerpo;
            if (error) {
                assertThrows(ErrorComunicacionException.class,
                        () -> new ClientePacientesHttp(URL, http).darDeBaja("12345678Z"), id);
            } else {
                assertEquals(new ResultadoBaja(true, "ok"),
                        new ClientePacientesHttp(URL, http).darDeBaja("12345678Z"), id);
            }
        }
    }
}
