package es.uclm.esi.iso2.radiodiagnostico.paciente;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URI;
import java.time.LocalDate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU23, unidades CH ({@code consultar} y {@code modificar}), RT ({@code ruta}) y CU (constructor),
 * con un {@code HttpClient} falso. Diseño: docs/testing/CdU23-diseno-pruebas.md (4.5 y 7.2).
 * Con dos variables por operación, pairwise coincide con el producto cartesiano.
 */
@DisplayName("CdU23 · ClienteModificacionPacientesHttp")
class ClienteModificacionPacientesHttpCdU23Test {

    private static final String URL_BASE = "http://localhost:7070";
    private static final URI URL_PACIENTE = URI.create("http://localhost:7070/pacientes/12345678Z");
    private static final DatosModificacionPaciente DATOS =
            new DatosModificacionPaciente("Lucía", "García López", LocalDate.of(1990, 5, 10), "600111222");
    private static final String JSON_DATOS = "{\"nombre\":\"Lucía\",\"apellidos\":\"García López\","
            + "\"fechaNacimiento\":\"1990-05-10\",\"telefono\":\"600111222\"}";
    private static final DatosPaciente PACIENTE =
            new DatosPaciente("12345678Z", "Lucía", "García López", LocalDate.of(1990, 5, 10), "600111222");
    private static final String JSON_PACIENTE = "{\"dni\":\"12345678Z\",\"nombre\":\"Lucía\","
            + "\"apellidos\":\"García López\",\"fechaNacimiento\":\"1990-05-10\",\"telefono\":\"600111222\"}";

    private final HttpClientFalsoCdU23 http = new HttpClientFalsoCdU23();

    /** Evita que la marca de interrupción de H8 llegue al test siguiente si este falla. */
    @AfterEach
    void limpiarInterrupcion() {
        Thread.interrupted();
    }

    @Nested
    @DisplayName("CH, RT y CU · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CH: consultar y modificar con cada respuesta del servidor")
        @CsvSource({
                "CH-PW-01, consultar, H1, CORRECTO", "CH-PW-02, consultar, H2, RECHAZO",
                "CH-PW-03, consultar, H3, NO_ENCONTRADO", "CH-PW-04, consultar, H4, EC",
                "CH-PW-05, consultar, H5, EC", "CH-PW-06, consultar, H6, EC", "CH-PW-07, consultar, H7, EC",
                "CH-PW-08, consultar, H8, EC", "CH-PW-09, consultar, H9, EC",
                "CH-PW-10, modificar, H1, CORRECTO", "CH-PW-11, modificar, H2, RECHAZO",
                "CH-PW-12, modificar, H3, NO_ENCONTRADO", "CH-PW-13, modificar, H4, EC",
                "CH-PW-14, modificar, H5, EC", "CH-PW-15, modificar, H6, EC", "CH-PW-16, modificar, H7, EC",
                "CH-PW-17, modificar, H8, EC", "CH-PW-18, modificar, H9, EC"})
        void respuestasEachUse(String id, String operacion, String respuesta, String esperado) {
            prepararRespuesta(respuesta);
            ClienteModificacionPacientesHttp cliente = new ClienteModificacionPacientesHttp(URL_BASE, http);
            boolean consultar = operacion.equals("consultar");

            switch (esperado) {
                case "CORRECTO" -> assertEquals(new ResultadoPaciente(true, false, "Correcto.", PACIENTE),
                        llamar(cliente, consultar), id);
                case "RECHAZO" -> assertEquals(new ResultadoPaciente(false, false,
                        "El campo nombre es obligatorio.", null), llamar(cliente, consultar), id);
                case "NO_ENCONTRADO" -> assertEquals(new ResultadoPaciente(false, true,
                        "No existe ningún paciente con el DNI 12345678Z.", null), llamar(cliente, consultar), id);
                default -> {
                    ErrorComunicacionException error = assertThrows(ErrorComunicacionException.class,
                            () -> llamar(cliente, consultar), id);
                    if (respuesta.equals("H8")) {
                        assertSame(http.falloRed, error.getCause(), id);
                    }
                    if (respuesta.equals("H9")) {
                        assertTrue(Thread.interrupted(), id + ": el hilo debe quedar marcado como interrumpido");
                    }
                }
            }
            assertEquals(1, http.peticiones.size(), id);
            assertEquals(consultar ? "GET" : "PUT", http.peticiones.get(0).method(), id);
            assertEquals(URL_PACIENTE, http.peticiones.get(0).uri(), id);
            if (!consultar) {
                assertEquals(JSON_DATOS, http.cuerpos.get(0), id);
            }
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CH: faltan el DNI o los datos: no se envía nada")
        @CsvSource({"CH-EU-19, consultar, sin DNI", "CH-EU-20, modificar, sin DNI", "CH-EU-21, modificar, sin datos"})
        void faltanDatosEachUse(String id, String operacion, String caso) {
            ClienteModificacionPacientesHttp cliente = new ClienteModificacionPacientesHttp(URL_BASE, http);

            assertThrows(IllegalArgumentException.class, () -> {
                if (operacion.equals("consultar")) {
                    cliente.consultar(null);
                } else {
                    cliente.modificar(caso.equals("sin DNI") ? null : "12345678Z",
                            caso.equals("sin DNI") ? DATOS : null);
                }
            }, id);
            assertEquals(0, http.peticiones.size(), id);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("RT: DNI codificado en la ruta")
        @CsvSource({"RT-EU-01, 12345678Z, /pacientes/12345678Z", "RT-EU-02, 1234 5678Z, /pacientes/1234%205678Z",
                "RT-EU-03, ../admin, /pacientes/..%2Fadmin", "RT-EU-04, '', /pacientes/"})
        void rutaEachUse(String id, String dni, String ruta) {
            assertEquals(ruta, ClienteModificacionPacientesHttp.ruta(dni), id);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CU: URL válidas")
        @CsvSource({"CU-PW-01, http://localhost:7070", "CU-PW-02, http://localhost:7070/",
                "CU-PW-03, http://localhost:7070///"})
        void urlValidaEachUse(String id, String url) {
            prepararRespuesta("H1");

            new ClienteModificacionPacientesHttp(url, http).consultar("12345678Z");

            assertEquals(URL_PACIENTE, http.peticiones.get(0).uri(), id);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CU: URL incorrectas: error de comunicación al enviar, sin enviar nada")
        @CsvSource({"CU-PW-05, http://servidor malo", "CU-PW-06, localhost:7070"})
        void urlIncorrectaEachUse(String id, String url) {
            ClienteModificacionPacientesHttp cliente = new ClienteModificacionPacientesHttp(url, http);

            assertThrows(ErrorComunicacionException.class, () -> cliente.consultar("12345678Z"), id);
            assertEquals(0, http.peticiones.size(), id);
        }

        @Test
        @DisplayName("CU-PW-04: la URL es obligatoria")
        void urlNulaEachUse() {
            assertThrows(NullPointerException.class, () -> new ClienteModificacionPacientesHttp(null, http));
        }
    }

    @Nested
    @DisplayName("CU · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CU: http null")
        @CsvSource({"CU-PW-07, http://localhost:7070", "CU-PW-08, http://localhost:7070/",
                "CU-PW-09, http://localhost:7070///", "CU-PW-10,", "CU-PW-11, http://servidor malo",
                "CU-PW-12, localhost:7070"})
        void httpNuloPairwise(String id, String url) {
            assertThrows(NullPointerException.class, () -> new ClienteModificacionPacientesHttp(url, null), id);
        }
    }

    private static ResultadoPaciente llamar(ClienteModificacionPacientesHttp cliente, boolean consultar) {
        return consultar ? cliente.consultar("12345678Z") : cliente.modificar("12345678Z", DATOS);
    }

    private void prepararRespuesta(String codigo) {
        switch (codigo) {
            case "H1" -> http.cuerpo = "{\"correcto\":true,\"noEncontrado\":false,\"mensaje\":\"Correcto.\","
                    + "\"paciente\":" + JSON_PACIENTE + "}";
            case "H2" -> {
                http.codigo = 400;
                http.cuerpo = "{\"correcto\":false,\"noEncontrado\":false,"
                        + "\"mensaje\":\"El campo nombre es obligatorio.\",\"paciente\":null}";
            }
            case "H3" -> {
                http.codigo = 404;
                http.cuerpo = "{\"correcto\":false,\"noEncontrado\":true,"
                        + "\"mensaje\":\"No existe ningún paciente con el DNI 12345678Z.\",\"paciente\":null}";
            }
            case "H4" -> {
                http.codigo = 500;
                http.cuerpo = "Internal server error";
            }
            case "H5" -> http.cuerpo = "";
            case "H6" -> http.cuerpo = "null";
            case "H7" -> http.cuerpo = "{\"otro\":1}";
            case "H8" -> http.falloRed = new IOException("Conexión rechazada");
            case "H9" -> http.interrupcion = new InterruptedException("Interrumpido");
            default -> throw new IllegalArgumentException(codigo);
        }
    }
}
