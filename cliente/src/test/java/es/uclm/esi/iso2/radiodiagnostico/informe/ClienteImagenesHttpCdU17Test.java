package es.uclm.esi.iso2.radiodiagnostico.informe;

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
 * CdU17, unidades CH y CU, con un {@code HttpClient} falso. Diseño: docs/testing/CdU17-diseno-pruebas.md
 * (4.6 y 7.3). Con dos variables, pairwise coincide con el producto cartesiano y contiene a each use.
 * Solo están los casos que no cubre {@link ClienteImagenesHttpTest}.
 */
@DisplayName("CdU17 · ClienteImagenesHttp")
class ClienteImagenesHttpCdU17Test {

    private static final String URL_BASE = "http://localhost:7070";
    private static final URI URL_IMAGENES = URI.create("http://localhost:7070/imagenes");
    private static final DatosImagen Y1 = new DatosImagen("INF-001", "12345678Z", "MED-001",
            "Radiografía", "torax.dcm", new byte[] {1, 2, 3});
    private static final DatosImagen Y3 = new DatosImagen("INF-001", "12345678Z", "MED-001",
            "Radiografía", "torax.dcm", new byte[0]);
    private static final String JSON_Y1 = "{\"idInforme\":\"INF-001\",\"dniPaciente\":\"12345678Z\","
            + "\"idMedico\":\"MED-001\",\"tipoPrueba\":\"Radiografía\",\"nombreFichero\":\"torax.dcm\","
            + "\"contenido\":\"AQID\"}";
    private static final String JSON_Y3 = JSON_Y1.replace("AQID", "");
    private static final String MENSAJE_CREADA = "Imagen IMG-001 creada para el informe INF-001.";
    private static final String MENSAJE_RECHAZO = "Formato no permitido.";

    private final HttpClientFalso http = new HttpClientFalso();

    /** Evita que la marca de interrupción de H8 llegue al test siguiente si este falla. */
    @AfterEach
    void limpiarInterrupcion() {
        Thread.interrupted();
    }

    @Nested
    @DisplayName("CH y CU · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CH: crearImagen")
        @CsvSource({"CH-PW-04, Y1, H4, EC", "CH-PW-06, Y1, H6, EC", "CH-PW-08, Y1, H8, EC",
                "CH-PW-09, Y2, H1, CREADA", "CH-PW-17, Y3, H1, CREADA"})
        void crearImagenEachUse(String id, String datos, String respuesta, String esperado) {
            comprobar(datos, respuesta, esperado);
        }

        @Test
        @DisplayName("CH-PW-05 · Posible fallo PF-8: el servidor responde null")
        void posibleFalloPf8EachUse() {
            comprobar("Y1", "H5", "EC");
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CU: URL válidas")
        @CsvSource({"CU-PW-01, http://localhost:7070", "CU-PW-02, http://localhost:7070/",
                "CU-PW-03, http://localhost:7070///"})
        void urlValidaEachUse(String id, String url) {
            http.codigo = 201;
            http.cuerpo = "{\"correcto\":true,\"mensaje\":\"" + MENSAJE_CREADA + "\"}";

            new ClienteImagenesHttp(url, http).crearImagen(Y1);

            assertEquals(URL_IMAGENES, http.peticiones.get(0).uri(), id);
        }

        @Test
        @DisplayName("CU-PW-04: la URL es obligatoria")
        void urlNulaEachUse() {
            assertThrows(NullPointerException.class, () -> new ClienteImagenesHttp(null, http));
        }

        @Test
        @DisplayName("CU-PW-05: la URL no es una URI")
        void urlNoValidaEachUse() {
            assertThrows(IllegalArgumentException.class,
                    () -> new ClienteImagenesHttp("http://servidor malo", http));
        }

        @Test
        @DisplayName("CU-PW-06: URL sin esquema (falla al enviar, CU-PF-01)")
        void urlSinEsquemaEachUse() {
            new ClienteImagenesHttp("localhost:7070", http);
        }
    }

    @Nested
    @DisplayName("CH y CU · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CH: crearImagen")
        @CsvSource({
                "CH-PW-10, Y2, H2, RECHAZO", "CH-PW-11, Y2, H3, EC", "CH-PW-12, Y2, H4, EC",
                "CH-PW-14, Y2, H6, EC", "CH-PW-15, Y2, H7, EC", "CH-PW-16, Y2, H8, EC",
                "CH-PW-18, Y3, H2, RECHAZO", "CH-PW-19, Y3, H3, EC", "CH-PW-20, Y3, H4, EC",
                "CH-PW-22, Y3, H6, EC", "CH-PW-23, Y3, H7, EC", "CH-PW-24, Y3, H8, EC"})
        void crearImagenPairwise(String id, String datos, String respuesta, String esperado) {
            comprobar(datos, respuesta, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("Posible fallo PF-8: el servidor responde null")
        @CsvSource({"CH-PW-13, Y2, H5, EC", "CH-PW-21, Y3, H5, EC"})
        void posibleFalloPf8Pairwise(String id, String datos, String respuesta, String esperado) {
            comprobar(datos, respuesta, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CU: http null")
        @CsvSource({"CU-PW-07, http://localhost:7070", "CU-PW-08, http://localhost:7070/",
                "CU-PW-09, http://localhost:7070///", "CU-PW-10, localhost:7070", "CU-PW-11,"})
        void httpNuloPairwise(String id, String url) {
            assertThrows(NullPointerException.class, () -> new ClienteImagenesHttp(url, null), id);
        }

        @Test
        @DisplayName("CU-PW-12: http null y la URL no es una URI (la URL se comprueba antes)")
        void httpNuloYUrlNoValidaPairwise() {
            assertThrows(IllegalArgumentException.class,
                    () -> new ClienteImagenesHttp("http://servidor malo", null));
        }
    }

    @Nested
    @DisplayName("CU · Posibles fallos")
    class PosiblesFallos {

        @Test
        @DisplayName("CU-PF-01 · Posible fallo PF-9: enviar con una URL sin esquema")
        void posibleFalloPf9() {
            ClienteImagenesHttp cliente = new ClienteImagenesHttp("localhost:7070", http);

            assertThrows(ErrorComunicacionException.class, () -> cliente.crearImagen(Y1));
            assertEquals(0, http.peticiones.size());
        }
    }

    /** Comprueba el resultado y que se envía un único POST a /imagenes con los datos en JSON. */
    private void comprobar(String codigoDatos, String codigoRespuesta, String esperado) {
        DatosImagen datos = switch (codigoDatos) {
            case "Y1" -> Y1;
            case "Y2" -> null;
            case "Y3" -> Y3;
            default -> throw new IllegalArgumentException(codigoDatos);
        };
        prepararRespuesta(codigoRespuesta);
        ClienteImagenesHttp cliente = new ClienteImagenesHttp(URL_BASE, http);

        switch (esperado) {
            case "CREADA" -> assertEquals(new ResultadoCreacionImagen(true, MENSAJE_CREADA),
                    cliente.crearImagen(datos));
            case "RECHAZO" -> assertEquals(new ResultadoCreacionImagen(false, MENSAJE_RECHAZO),
                    cliente.crearImagen(datos));
            case "EC" -> {
                ErrorComunicacionException excepcion = assertThrows(ErrorComunicacionException.class,
                        () -> cliente.crearImagen(datos));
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
        assertEquals(URL_IMAGENES, http.peticiones.get(0).uri());
        String jsonEsperado = switch (codigoDatos) {
            case "Y1" -> JSON_Y1;
            case "Y2" -> "null";
            default -> JSON_Y3;
        };
        assertEquals(jsonEsperado, http.cuerpos.get(0));
    }

    private void prepararRespuesta(String codigoRespuesta) {
        switch (codigoRespuesta) {
            case "H1" -> {
                http.codigo = 201;
                http.cuerpo = "{\"correcto\":true,\"mensaje\":\"" + MENSAJE_CREADA + "\"}";
            }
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
