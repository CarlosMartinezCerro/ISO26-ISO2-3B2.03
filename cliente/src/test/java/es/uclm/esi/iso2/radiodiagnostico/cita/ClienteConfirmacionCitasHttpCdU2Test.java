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
 * CdU2, unidades CH, RT y CU, con un {@code HttpClient} falso. Diseño: docs/testing/CdU2-diseno-pruebas.md
 * (4.4, 6.2 y 7.2). Con dos variables, pairwise coincide con el producto cartesiano y contiene a each use.
 * Solo están los casos que no cubre {@link ClienteConfirmacionCitasHttpTest}.
 */
@DisplayName("CdU2 · ClienteConfirmacionCitasHttp")
class ClienteConfirmacionCitasHttpCdU2Test {

    private static final String URL_BASE = "http://localhost:7070";
    private static final DatosConfirmacionCita Y1 = new DatosConfirmacionCita("CITA-SOL-001", "12345678Z");
    private static final DatosConfirmacionCita Y3 = new DatosConfirmacionCita("CITA/1 A", "12345678Z");
    private static final URI URL_Y1 = URI.create("http://localhost:7070/citas/CITA-SOL-001/confirmacion");
    private static final URI URL_Y3 = URI.create("http://localhost:7070/citas/CITA%2F1%20A/confirmacion");
    private static final String MENSAJE_CONFIRMADA = "Cita confirmada.";
    private static final String MENSAJE_RECHAZO = "La cita ya está CONFIRMADA.";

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
        @DisplayName("CH: confirmarCita")
        @CsvSource({"CH-PW-03, Y1, H3, EC", "CH-PW-04, Y1, H4, EC", "CH-PW-06, Y1, H6, EC",
                "CH-PW-08, Y1, H8, EC", "CH-PW-17, Y3, H1, CONFIRMADA"})
        void confirmarCitaEachUse(String id, String datos, String respuesta, String esperado) {
            comprobar(datos, respuesta, esperado);
        }

        @Test
        @DisplayName("CH-PW-05 · Posible fallo PF-8: el servidor responde null")
        void posibleFalloPf8EachUse() {
            comprobar("Y1", "H5", "EC");
        }

        @Test
        @DisplayName("CH-PW-09: datos null, no se envía nada")
        void datosNulosEachUse() {
            comprobarDatosNulos("H1");
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("RT: ruta de la cita codificada")
        @CsvSource({"RT-EU-03, Ñ, /citas/%C3%91/confirmacion",
                "RT-EU-04, '', /citas//confirmacion"})
        void rutaEachUse(String id, String idCita, String ruta) {
            assertEquals(ruta, ClienteConfirmacionCitasHttp.ruta(idCita), id);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CU: URL válidas")
        @CsvSource({"CU-PW-01, http://localhost:7070", "CU-PW-02, http://localhost:7070/",
                "CU-PW-03, http://localhost:7070///"})
        void urlValidaEachUse(String id, String url) {
            http.cuerpo = "{\"correcto\":true,\"mensaje\":\"" + MENSAJE_CONFIRMADA + "\"}";

            new ClienteConfirmacionCitasHttp(url, http).confirmarCita(Y1);

            assertEquals(URL_Y1, http.peticiones.get(0).uri(), id);
        }

        @Test
        @DisplayName("CU-PW-04: la URL es obligatoria")
        void urlNulaEachUse() {
            assertThrows(NullPointerException.class, () -> new ClienteConfirmacionCitasHttp(null, http));
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CU: URL incorrectas, se crea el objeto (fallan al enviar, CU-PF-01 y 02)")
        @CsvSource({"CU-PW-05, http://servidor malo", "CU-PW-06, localhost:7070"})
        void urlIncorrectaEachUse(String id, String url) {
            new ClienteConfirmacionCitasHttp(url, http);
        }
    }

    @Nested
    @DisplayName("CH y CU · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CH: confirmarCita")
        @CsvSource({
                "CH-PW-18, Y3, H2, RECHAZO", "CH-PW-19, Y3, H3, EC", "CH-PW-20, Y3, H4, EC",
                "CH-PW-22, Y3, H6, EC", "CH-PW-23, Y3, H7, EC", "CH-PW-24, Y3, H8, EC"})
        void confirmarCitaPairwise(String id, String datos, String respuesta, String esperado) {
            comprobar(datos, respuesta, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CH: datos null con cualquier respuesta, no se envía nada")
        @CsvSource({"CH-PW-10, H2", "CH-PW-11, H3", "CH-PW-12, H4", "CH-PW-13, H5",
                "CH-PW-14, H6", "CH-PW-15, H7", "CH-PW-16, H8"})
        void datosNulosPairwise(String id, String respuesta) {
            comprobarDatosNulos(respuesta);
        }

        @Test
        @DisplayName("CH-PW-21 · Posible fallo PF-8: el servidor responde null")
        void posibleFalloPf8Pairwise() {
            comprobar("Y3", "H5", "EC");
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CU: http null")
        @CsvSource({"CU-PW-07, http://localhost:7070", "CU-PW-08, http://localhost:7070/",
                "CU-PW-09, http://localhost:7070///", "CU-PW-10,", "CU-PW-11, http://servidor malo",
                "CU-PW-12, localhost:7070"})
        void httpNuloPairwise(String id, String url) {
            assertThrows(NullPointerException.class, () -> new ClienteConfirmacionCitasHttp(url, null), id);
        }
    }

    @Nested
    @DisplayName("CU · Posibles fallos")
    class PosiblesFallos {

        @ParameterizedTest(name = "{0}")
        @DisplayName("Posible fallo PF-12: enviar con una URL incorrecta")
        @CsvSource({"CU-PF-01, http://servidor malo", "CU-PF-02, localhost:7070"})
        void posibleFalloPf12(String id, String url) {
            ClienteConfirmacionCitasHttp cliente = new ClienteConfirmacionCitasHttp(url, http);

            assertThrows(ErrorComunicacionException.class, () -> cliente.confirmarCita(Y1), id);
            assertEquals(0, http.peticiones.size(), id);
        }
    }

    private void comprobarDatosNulos(String codigoRespuesta) {
        prepararRespuesta(codigoRespuesta);
        ClienteConfirmacionCitasHttp cliente = new ClienteConfirmacionCitasHttp(URL_BASE, http);

        assertThrows(NullPointerException.class, () -> cliente.confirmarCita(null));
        assertEquals(0, http.peticiones.size());
    }

    /** Comprueba el resultado y que se envía un único POST a la ruta de la cita con los datos en JSON. */
    private void comprobar(String codigoDatos, String codigoRespuesta, String esperado) {
        DatosConfirmacionCita datos = codigoDatos.equals("Y1") ? Y1 : Y3;
        prepararRespuesta(codigoRespuesta);
        ClienteConfirmacionCitasHttp cliente = new ClienteConfirmacionCitasHttp(URL_BASE, http);

        switch (esperado) {
            case "CONFIRMADA" -> assertEquals(new ResultadoConfirmacion(true, MENSAJE_CONFIRMADA),
                    cliente.confirmarCita(datos));
            case "RECHAZO" -> assertEquals(new ResultadoConfirmacion(false, MENSAJE_RECHAZO),
                    cliente.confirmarCita(datos));
            case "EC" -> {
                ErrorComunicacionException excepcion = assertThrows(ErrorComunicacionException.class,
                        () -> cliente.confirmarCita(datos));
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
        assertEquals(codigoDatos.equals("Y1") ? URL_Y1 : URL_Y3, http.peticiones.get(0).uri());
        assertEquals("{\"idCita\":\"" + datos.idCita() + "\",\"dniPaciente\":\"12345678Z\"}",
                http.cuerpos.get(0));
    }

    private void prepararRespuesta(String codigoRespuesta) {
        switch (codigoRespuesta) {
            case "H1" -> http.cuerpo = "{\"correcto\":true,\"mensaje\":\"" + MENSAJE_CONFIRMADA + "\"}";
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
