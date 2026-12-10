package es.uclm.esi.iso2.radiodiagnostico.configuracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.time.LocalTime;
import java.util.List;
import java.util.function.Supplier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU33, unidades HG, HH, HR, HA, HM y HU. Diseño: docs/testing/CdU33-diseno-pruebas.md (apartado 4.9).
 * El servidor se sustituye por {@link HttpClientFalso}. Datos ficticios (RGPD).
 * Los cuerpos enviados se comparan como JSON: las horas salen como {@code "09:00:00"} (ISO), que el servidor acepta.
 */
@DisplayName("CdU33 · ClienteConfiguracionHttp")
class ClienteConfiguracionHttpCdU33Test {

    private static final String URL = "http://localhost:7070";
    private static final String[] URLS = {URL, URL + "/", URL + "///", null, "localhost:7070", ""};
    private static final ObjectMapper JSON = new ObjectMapper();

    private static final ResultadoParametros PARAMETROS = new ResultadoParametros(true, "Parámetros del sistema.",
            new HorarioCitacion(LocalTime.of(9, 0), LocalTime.of(14, 0), 60),
            List.of(new TipoPrueba("TAC", true, true), new TipoPrueba("Radiografía", false, true)));
    private static final String PARAMETROS_JSON = "{\"correcto\":true,\"mensaje\":\"Parámetros del sistema.\","
            + "\"horario\":{\"apertura\":\"09:00:00\",\"cierre\":\"14:00\",\"duracionMinutos\":60,\"otro\":1},"
            + "\"tiposPrueba\":[{\"nombre\":\"TAC\",\"admiteSeguimiento\":true,\"disponible\":true},"
            + "{\"nombre\":\"Radiografía\",\"admiteSeguimiento\":false,\"disponible\":true}],\"otro\":1}";
    private static final String ERROR_CONSULTA =
            "No se han podido consultar los parámetros. Inténtelo de nuevo más tarde.";
    private static final String EXITO = "Operación realizada.";
    private static final String RECHAZO = "Dato no válido.";
    private static final String NO_EXISTE = "No existe el tipo de prueba.";
    private static final String ERROR_CAMBIO = "No se ha podido guardar el parámetro. Inténtelo de nuevo más tarde.";

    private static final DatosHorario HORARIO = new DatosHorario(LocalTime.of(9, 0), LocalTime.of(14, 0), 60);
    private static final String CUERPO_HORARIO =
            "{\"horaApertura\":\"09:00:00\",\"horaCierre\":\"14:00:00\",\"duracionMinutos\":60}";
    private static final DatosTipoPrueba ALTA = new DatosTipoPrueba("Densitometría", true, null);
    private static final String CUERPO_ALTA = "{\"nombre\":\"Densitometría\",\"admiteSeguimiento\":true}";
    private static final String[] NOMBRE = {"TAC", "Resonancia magnética", "A/B", null};
    private static final String[] RUTA_TIPO = {"/parametros/tipos-prueba/TAC",
            "/parametros/tipos-prueba/Resonancia%20magn%C3%A9tica", "/parametros/tipos-prueba/A%2FB"};
    private static final String CUERPO_CAMBIO = "{\"disponible\":false,\"admiteSeguimiento\":true}";

    @Nested
    @DisplayName("HG, HH, HR y HA · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("HG-EU-01 a HG-EU-07")
        @CsvSource(delimiter = '|', value = {
                "HG-EU-01 = HG-DC-01 (false) | L1 | RES(200)", "HG-EU-02 | L2 | RES(500)",
                "HG-EU-03 = HG-DC-01 (true) | L3 | EC", "HG-EU-04 | L4 | EC", "HG-EU-05 | L5 | EC",
                "HG-EU-06 | L6 | EC", "HG-EU-07 | L7 | EC+INT"})
        void consultar(String id, String respuesta, String esperado) {
            HttpClientFalso http = new HttpClientFalso();
            switch (respuesta.trim()) {
                case "L1" -> responder(http, 200, PARAMETROS_JSON);
                case "L2" -> responder(http, 500, "{\"correcto\":false,\"mensaje\":\"" + ERROR_CONSULTA
                        + "\",\"horario\":null,\"tiposPrueba\":[]}");
                case "L3" -> responder(http, 200, "null");
                case "L4" -> responder(http, 200, "");
                case "L5" -> responder(http, 404, "Not found");
                case "L6" -> http.falloRed = new IOException("Servidor no disponible");
                default -> http.interrupcion = new InterruptedException("interrumpido");
            }
            ClienteConfiguracionHttp cliente = new ClienteConfiguracionHttp(URL, http);

            comprobarRespuesta(id, esperado, cliente::consultar, esperado.trim().equals("RES(200)") ? PARAMETROS
                    : new ResultadoParametros(false, ERROR_CONSULTA, null, List.of()));
            comprobarPeticion(id, http, "GET", URL + "/parametros", "");
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("HH-EU-01 a HH-EU-07, HR-EU-01 a HR-EU-07 y HA-EU-01 a HA-EU-07")
        @CsvSource(delimiter = '|', value = {
                "HH-EU-01 | L1 | RES(200)", "HH-EU-02 | L2 | RES(400)", "HH-EU-03 | L3 | RES(500)",
                "HH-EU-04 | L4 | EC", "HH-EU-05 | L5 | EC", "HH-EU-06 | L6 | EC", "HH-EU-07 | L7 | EC+INT",
                "HR-EU-01 | L1 | RES(200)", "HR-EU-02 | L2 | RES(400)", "HR-EU-03 | L3 | RES(500)",
                "HR-EU-04 | L4 | EC", "HR-EU-05 | L5 | EC", "HR-EU-06 | L6 | EC", "HR-EU-07 | L7 | EC+INT",
                "HA-EU-01 | L1 | RES(200)", "HA-EU-02 | L2 | RES(400)", "HA-EU-03 | L3 | RES(500)",
                "HA-EU-04 | L4 | EC", "HA-EU-05 | L5 | EC", "HA-EU-06 | L6 | EC", "HA-EU-07 | L7 | EC+INT"})
        void cambios(String id, String respuesta, String esperado) {
            HttpClientFalso http = servidorCambio(switch (respuesta.trim()) {
                case "L3" -> "L4";
                case "L4" -> "L5";
                case "L5" -> "L6";
                case "L6" -> "L7";
                case "L7" -> "L8";
                default -> respuesta.trim();
            });
            ClienteConfiguracionHttp cliente = new ClienteConfiguracionHttp(URL, http);
            String unidad = id.substring(0, 2);
            Supplier<Object> llamada = switch (unidad) {
                case "HH" -> () -> cliente.cambiarHorario(HORARIO);
                case "HR" -> cliente::restablecerHorario;
                default -> () -> cliente.darDeAltaTipoPrueba(ALTA);
            };

            comprobarRespuesta(id, esperado, llamada, resultadoCambio(esperado));
            switch (unidad) {
                case "HH" -> comprobarPeticion(id, http, "PUT", URL + "/parametros/horario", CUERPO_HORARIO);
                case "HR" -> comprobarPeticion(id, http, "DELETE", URL + "/parametros/horario", "");
                default -> comprobarPeticion(id, http, "POST", URL + "/parametros/tipos-prueba", CUERPO_ALTA);
            }
        }
    }

    @Nested
    @DisplayName("HM y HU · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("HM-PW-01 a HM-PW-28 (each use: 01 a 08, 15 y 22)")
        @CsvSource(delimiter = '|', value = {
                "HM-PW-01 | Y1 L1 | RES(200)", "HM-PW-02 | Y1 L2 | RES(400)", "HM-PW-03 | Y1 L3 | RES(404)",
                "HM-PW-04 | Y1 L4 | RES(500)", "HM-PW-05 | Y1 L5 | EC", "HM-PW-06 | Y1 L6 | EC",
                "HM-PW-07 | Y1 L7 | EC+INT",
                "HM-PW-08 | Y2 L1 | RES(200)", "HM-PW-09 | Y2 L2 | RES(400)", "HM-PW-10 | Y2 L3 | RES(404)",
                "HM-PW-11 | Y2 L4 | RES(500)", "HM-PW-12 | Y2 L5 | EC", "HM-PW-13 | Y2 L6 | EC",
                "HM-PW-14 | Y2 L7 | EC+INT",
                "HM-PW-15 | Y3 L1 | RES(200)", "HM-PW-16 | Y3 L2 | RES(400)", "HM-PW-17 | Y3 L3 | RES(404)",
                "HM-PW-18 | Y3 L4 | RES(500)", "HM-PW-19 | Y3 L5 | EC", "HM-PW-20 | Y3 L6 | EC",
                "HM-PW-21 | Y3 L7 | EC+INT",
                "HM-PW-22 | Y4 L1 | NPE", "HM-PW-23 | Y4 L2 | NPE", "HM-PW-24 | Y4 L3 | NPE", "HM-PW-25 | Y4 L4 | NPE",
                "HM-PW-26 | Y4 L5 | NPE", "HM-PW-27 | Y4 L6 | NPE", "HM-PW-28 | Y4 L7 | NPE"})
        void modificarPairwise(String id, String entradas, String esperado) {
            String[] codigos = entradas.trim().split(" ");
            int y = Integer.parseInt(codigos[0].substring(1)) - 1;
            HttpClientFalso http = servidorCambio(switch (codigos[1]) {
                case "L6" -> "L7";
                case "L7" -> "L8";
                default -> codigos[1];
            });
            ClienteConfiguracionHttp cliente = new ClienteConfiguracionHttp(URL, http);
            DatosTipoPrueba datos = new DatosTipoPrueba(NOMBRE[y], true, false);

            if (esperado.trim().equals("NPE")) {
                assertThrows(NullPointerException.class, () -> cliente.modificarTipoPrueba(datos), id);
                assertEquals(0, http.peticiones.size(), id + ": no debe enviar nada");
                return;
            }
            comprobarRespuesta(id, esperado, () -> cliente.modificarTipoPrueba(datos), resultadoCambio(esperado));
            comprobarPeticion(id, http, "PUT", URL + RUTA_TIPO[y], CUERPO_CAMBIO);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("HU-PW-01 a HU-PW-12 (each use: 01, 02, 03, 05, 07, 09 y 11)")
        @CsvSource(delimiter = '|', value = {
                "HU-PW-01 | U1 H1 | RES(200)", "HU-PW-02 | U1 H2 | NPE", "HU-PW-03 | U2 H1 | RES(200)",
                "HU-PW-04 | U2 H2 | NPE", "HU-PW-05 | U3 H1 | RES(200)", "HU-PW-06 | U3 H2 | NPE",
                "HU-PW-07 | U4 H1 | NPE", "HU-PW-08 | U4 H2 | NPE", "HU-PW-09 | U5 H1 | EC", "HU-PW-10 | U5 H2 | NPE",
                "HU-PW-11 | U6 H1 | EC", "HU-PW-12 | U6 H2 | NPE"})
        void constructoresPairwise(String id, String entradas, String esperado) {
            String[] codigos = entradas.trim().split(" ");
            String url = URLS[Integer.parseInt(codigos[0].substring(1)) - 1];
            HttpClientFalso http = null;
            if (codigos[1].equals("H1")) {
                http = new HttpClientFalso();
                responder(http, 200, PARAMETROS_JSON);
            }
            HttpClientFalso falso = http;

            if (esperado.trim().equals("NPE")) {
                assertThrows(NullPointerException.class, () -> new ClienteConfiguracionHttp(url, falso), id);
                return;
            }
            ClienteConfiguracionHttp cliente = new ClienteConfiguracionHttp(url, falso);
            if (esperado.trim().equals("EC")) {
                assertThrows(ErrorComunicacionException.class, cliente::consultar, id);
                return;
            }
            assertEquals(PARAMETROS, cliente.consultar(), id);
            comprobarPeticion(id, falso, "GET", URL + "/parametros", "");
        }
    }

    private static ResultadoConfiguracion resultadoCambio(String esperado) {
        return switch (esperado.trim()) {
            case "RES(200)" -> new ResultadoConfiguracion(true, EXITO);
            case "RES(400)" -> new ResultadoConfiguracion(false, RECHAZO);
            case "RES(404)" -> new ResultadoConfiguracion(false, NO_EXISTE);
            default -> new ResultadoConfiguracion(false, ERROR_CAMBIO);
        };
    }

    /** L1 200, L2 400, L3 404, L4 500, L5 null, L6 vacía, L7 IOException, L8 InterruptedException. */
    private static HttpClientFalso servidorCambio(String respuesta) {
        HttpClientFalso http = new HttpClientFalso();
        switch (respuesta) {
            case "L1" -> responder(http, 200, "{\"correcto\":true,\"mensaje\":\"" + EXITO + "\"}");
            case "L2" -> responder(http, 400, "{\"correcto\":false,\"mensaje\":\"" + RECHAZO + "\"}");
            case "L3" -> responder(http, 404, "{\"correcto\":false,\"mensaje\":\"" + NO_EXISTE + "\"}");
            case "L4" -> responder(http, 500, "{\"correcto\":false,\"mensaje\":\"" + ERROR_CAMBIO + "\"}");
            case "L5" -> responder(http, 200, "null");
            case "L6" -> responder(http, 200, "");
            case "L7" -> http.falloRed = new IOException("Servidor no disponible");
            default -> http.interrupcion = new InterruptedException("interrumpido");
        }
        return http;
    }

    private static void responder(HttpClientFalso http, int codigo, String cuerpo) {
        http.codigo = codigo;
        http.cuerpo = cuerpo;
    }

    private static void comprobarRespuesta(String id, String esperado, Supplier<Object> llamada, Object resultado) {
        switch (esperado.trim()) {
            case "EC" -> assertThrows(ErrorComunicacionException.class, llamada::get, id);
            case "EC+INT" -> {
                try {
                    assertThrows(ErrorComunicacionException.class, llamada::get, id);
                    assertTrue(Thread.currentThread().isInterrupted(), id + ": el hilo debe quedar interrumpido");
                } finally {
                    Thread.interrupted();
                }
            }
            default -> assertEquals(resultado, llamada.get(), id);
        }
    }

    private static void comprobarPeticion(String id, HttpClientFalso http, String metodo, String uri, String cuerpo) {
        assertEquals(1, http.peticiones.size(), id + ": una petición");
        assertEquals(metodo, http.peticiones.get(0).method(), id);
        assertEquals(uri, http.peticiones.get(0).uri().toString(), id);
        try {
            assertEquals(cuerpo.isEmpty() ? null : JSON.readTree(cuerpo),
                    http.cuerpos.get(0).isEmpty() ? null : JSON.readTree(http.cuerpos.get(0)), id + ": cuerpo enviado");
        } catch (IOException e) {
            throw new AssertionError(id + ": el cuerpo no es JSON", e);
        }
    }
}
