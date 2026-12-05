package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU4, unidades CH, RT y CU, con un {@code HttpClient} falso. Diseño: docs/testing/CdU4-diseno-pruebas.md
 * (4.4 y 7.2). Con dos variables, pairwise coincide con el producto cartesiano y contiene a each use.
 */
@DisplayName("CdU4 · ClienteCancelacionCitasPacienteHttp")
class ClienteCancelacionCitasPacienteHttpCdU4Test {

    private static final String URL_BASE = "http://localhost:7070";
    private static final DatosCancelacionCitaPaciente Y1 =
            new DatosCancelacionCitaPaciente("CITA-SOL-001", "12345678Z", "No puedo acudir");
    private static final DatosCancelacionCitaPaciente Y4 =
            new DatosCancelacionCitaPaciente("CITA/1 A", "12345678Z", "No puedo acudir");
    private static final URI URL_Y1 =
            URI.create("http://localhost:7070/citas/CITA-SOL-001/cancelacion-paciente");
    private static final URI URL_Y4 =
            URI.create("http://localhost:7070/citas/CITA%2F1%20A/cancelacion-paciente");
    private static final String JSON = "{\"dniPaciente\":\"12345678Z\",\"motivo\":\"No puedo acudir\"}";
    private static final String MENSAJE_CANCELADA = "Su cita CITA-SOL-001 ha quedado cancelada.";
    private static final String MENSAJE_RECHAZO = "La cita CITA-SOL-001 ya está cancelada.";

    private final HttpClientFalso http = new HttpClientFalso();

    /** Evita que la marca de interrupción de H8 llegue al test siguiente si este falla. */
    @AfterEach
    void limpiarInterrupcion() {
        Thread.interrupted();
    }

    @Nested
    @DisplayName("CH, RT y CU · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CH: datos Y1 con cada respuesta del servidor")
        @CsvSource({"CH-PW-01, Y1, H1, CANCELADA", "CH-PW-02, Y1, H2, RECHAZO", "CH-PW-03, Y1, H3, EC",
                "CH-PW-04, Y1, H4, EC", "CH-PW-05, Y1, H5, EC", "CH-PW-06, Y1, H6, EC",
                "CH-PW-07, Y1, H7, EC", "CH-PW-08, Y1, H8, EC", "CH-PW-25, Y4, H1, CANCELADA"})
        void cancelarCitaEachUse(String id, String datos, String respuesta, String esperado) {
            comprobar(datos, respuesta, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CH: sin datos o sin código no se envía nada")
        @CsvSource({"CH-PW-09, Y2", "CH-PW-17, Y3"})
        void datosIncompletosEachUse(String id, String datos) {
            prepararRespuesta("H1");
            ClienteCancelacionCitasPacienteHttp cliente = new ClienteCancelacionCitasPacienteHttp(URL_BASE, http);

            assertThrows(IllegalArgumentException.class, () -> cliente.cancelarCita(datos(datos)), id);
            assertEquals(0, http.peticiones.size(), id);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("RT: ruta de la cita codificada")
        @CsvSource({"RT-EU-01, CITA-SOL-001, /citas/CITA-SOL-001/cancelacion-paciente",
                "RT-EU-02, CITA/1 A, /citas/CITA%2F1%20A/cancelacion-paciente",
                "RT-EU-03, Ñ, /citas/%C3%91/cancelacion-paciente",
                "RT-EU-04, '', /citas//cancelacion-paciente"})
        void rutaEachUse(String id, String idCita, String ruta) {
            assertEquals(ruta, ClienteCancelacionCitasPacienteHttp.ruta(idCita), id);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CU: URL válidas")
        @CsvSource({"CU-PW-01, http://localhost:7070", "CU-PW-02, http://localhost:7070/",
                "CU-PW-03, http://localhost:7070///"})
        void urlValidaEachUse(String id, String url) {
            prepararRespuesta("H1");

            new ClienteCancelacionCitasPacienteHttp(url, http).cancelarCita(Y1);

            assertEquals(URL_Y1, http.peticiones.get(0).uri(), id);
        }

        @Test
        @DisplayName("CU-PW-04: la URL es obligatoria")
        void urlNulaEachUse() {
            assertThrows(NullPointerException.class, () -> new ClienteCancelacionCitasPacienteHttp(null, http));
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CU: URL incorrectas: error de comunicación al enviar, sin enviar nada")
        @CsvSource({"CU-PW-05, http://servidor malo", "CU-PW-06, localhost:7070"})
        void urlIncorrectaEachUse(String id, String url) {
            ClienteCancelacionCitasPacienteHttp cliente = new ClienteCancelacionCitasPacienteHttp(url, http);

            assertThrows(ErrorComunicacionException.class, () -> cliente.cancelarCita(Y1), id);
            assertEquals(0, http.peticiones.size(), id);
        }
    }

    @Nested
    @DisplayName("CH y CU · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CH: id con caracteres especiales y cada respuesta")
        @CsvSource({"CH-PW-26, Y4, H2, RECHAZO", "CH-PW-27, Y4, H3, EC", "CH-PW-28, Y4, H4, EC",
                "CH-PW-29, Y4, H5, EC", "CH-PW-30, Y4, H6, EC", "CH-PW-31, Y4, H7, EC", "CH-PW-32, Y4, H8, EC"})
        void idEspecialPairwise(String id, String datos, String respuesta, String esperado) {
            comprobar(datos, respuesta, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CH: datos incompletos con cualquier respuesta, no se envía nada")
        @CsvSource({"CH-PW-10, Y2, H2", "CH-PW-11, Y2, H3", "CH-PW-12, Y2, H4", "CH-PW-13, Y2, H5",
                "CH-PW-14, Y2, H6", "CH-PW-15, Y2, H7", "CH-PW-16, Y2, H8",
                "CH-PW-18, Y3, H2", "CH-PW-19, Y3, H3", "CH-PW-20, Y3, H4", "CH-PW-21, Y3, H5",
                "CH-PW-22, Y3, H6", "CH-PW-23, Y3, H7", "CH-PW-24, Y3, H8"})
        void datosIncompletosPairwise(String id, String datos, String respuesta) {
            prepararRespuesta(respuesta);
            ClienteCancelacionCitasPacienteHttp cliente = new ClienteCancelacionCitasPacienteHttp(URL_BASE, http);

            assertThrows(IllegalArgumentException.class, () -> cliente.cancelarCita(datos(datos)), id);
            assertEquals(0, http.peticiones.size(), id);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CU: http null")
        @CsvSource({"CU-PW-07, http://localhost:7070", "CU-PW-08, http://localhost:7070/",
                "CU-PW-09, http://localhost:7070///", "CU-PW-10,", "CU-PW-11, http://servidor malo",
                "CU-PW-12, localhost:7070"})
        void httpNuloPairwise(String id, String url) {
            assertThrows(NullPointerException.class,
                    () -> new ClienteCancelacionCitasPacienteHttp(url, null), id);
        }
    }

    private static DatosCancelacionCitaPaciente datos(String codigo) {
        return switch (codigo) {
            case "Y1" -> Y1;
            case "Y2" -> null;
            case "Y3" -> new DatosCancelacionCitaPaciente(null, "12345678Z", "No puedo acudir");
            case "Y4" -> Y4;
            default -> throw new IllegalArgumentException(codigo);
        };
    }

    /** Comprueba el resultado y que se envía un único POST a la ruta de la cita con el DNI y el motivo. */
    private void comprobar(String codigoDatos, String codigoRespuesta, String esperado) {
        DatosCancelacionCitaPaciente datos = datos(codigoDatos);
        prepararRespuesta(codigoRespuesta);
        ClienteCancelacionCitasPacienteHttp cliente = new ClienteCancelacionCitasPacienteHttp(URL_BASE, http);

        switch (esperado) {
            case "CANCELADA" -> assertEquals(new ResultadoCancelacion(true, MENSAJE_CANCELADA),
                    cliente.cancelarCita(datos));
            case "RECHAZO" -> assertEquals(new ResultadoCancelacion(false, MENSAJE_RECHAZO),
                    cliente.cancelarCita(datos));
            case "EC" -> {
                ErrorComunicacionException excepcion = assertThrows(ErrorComunicacionException.class,
                        () -> cliente.cancelarCita(datos));
                if (codigoRespuesta.equals("H7")) {
                    assertSame(http.falloRed, excepcion.getCause());
                }
                if (codigoRespuesta.equals("H8")) {
                    assertTrue(Thread.interrupted(), "El hilo debe quedar marcado como interrumpido");
                }
            }
            default -> throw new IllegalArgumentException(esperado);
        }

        assertEquals(1, http.peticiones.size());
        assertEquals("POST", http.peticiones.get(0).method());
        assertEquals(codigoDatos.equals("Y1") ? URL_Y1 : URL_Y4, http.peticiones.get(0).uri());
        assertEquals(JSON, http.cuerpos.get(0));
    }

    private void prepararRespuesta(String codigoRespuesta) {
        switch (codigoRespuesta) {
            case "H1" -> http.cuerpo = "{\"correcto\":true,\"mensaje\":\"" + MENSAJE_CANCELADA + "\"}";
            case "H2" -> {
                http.codigo = 400;
                http.cuerpo = "{\"correcto\":false,\"mensaje\":\"" + MENSAJE_RECHAZO + "\"}";
            }
            case "H3" -> {
                http.codigo = 500;
                http.cuerpo = "Internal server error";
            }
            case "H4" -> http.cuerpo = "";
            case "H5" -> http.cuerpo = "null";
            case "H6" -> http.cuerpo = "{\"otro\":1}";
            case "H7" -> http.falloRed = new IOException("Conexión rechazada");
            case "H8" -> http.interrupcion = new InterruptedException("Interrumpido");
            default -> throw new IllegalArgumentException(codigoRespuesta);
        }
    }
}
