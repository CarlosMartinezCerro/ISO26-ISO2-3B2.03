package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Supplier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU30, unidades HQ, HP y HU. Diseño: docs/testing/CdU30-diseno-pruebas.md (apartado 4.9).
 * El servidor se sustituye por {@link HttpClientFalso}. Datos ficticios (RGPD).
 */
@DisplayName("CdU30 · ClienteGestionPrioridadesHttp")
class ClienteGestionPrioridadesHttpCdU30Test {

    private static final String URL = "http://localhost:7070";
    private static final String[] FILTRO = {null, "URGENTE", "muy urgente"};
    private static final String[] RUTA_CONSULTA = {"/solicitudes/prioridades", "/solicitudes/prioridades?prioridad=URGENTE",
            "/solicitudes/prioridades?prioridad=muy%20urgente"};
    private static final DatosCambioPrioridad[] DATOS = {
            new DatosCambioPrioridad("SOL-001", "URGENTE", "Empeoramiento clínico"),
            new DatosCambioPrioridad("SOL/1 A", "URGENTE", "Empeoramiento clínico"),
            new DatosCambioPrioridad("SOL-001", "URGENTE", "Cambio \"urgente\" del año"),
            new DatosCambioPrioridad(null, "URGENTE", "Empeoramiento clínico")};
    private static final String[] RUTA_CAMBIO = {"/solicitudes/SOL-001/prioridad", "/solicitudes/SOL%2F1%20A/prioridad",
            "/solicitudes/SOL-001/prioridad"};
    private static final String[] CUERPO_CAMBIO = {
            "{\"prioridad\":\"URGENTE\",\"motivo\":\"Empeoramiento clínico\"}",
            "{\"prioridad\":\"URGENTE\",\"motivo\":\"Empeoramiento clínico\"}",
            "{\"prioridad\":\"URGENTE\",\"motivo\":\"Cambio \\\"urgente\\\" del año\"}"};
    private static final String[] URLS = {URL, URL + "/", URL + "///", null, "localhost:7070", ""};

    private static final List<SolicitudPrueba> DOS = List.of(
            new SolicitudPrueba("SOL-001", "FICTICIO-001", "00000001R", "Radiografía", "URGENTE", "PENDIENTE",
                    LocalDateTime.of(2026, 12, 1, 9, 0)),
            new SolicitudPrueba("SOL-002", "FICTICIO-002", "00000001R", "TAC", "URGENTE", "PENDIENTE", null));
    private static final String LISTA_JSON = "[{\"id\":\"SOL-001\",\"dniPaciente\":\"FICTICIO-001\","
            + "\"dniMedico\":\"00000001R\",\"tipoPrueba\":\"Radiografía\",\"prioridad\":\"URGENTE\","
            + "\"estado\":\"PENDIENTE\",\"fechaSolicitud\":\"2026-12-01T09:00:00\",\"otro\":1},"
            + "{\"id\":\"SOL-002\",\"dniPaciente\":\"FICTICIO-002\",\"dniMedico\":\"00000001R\",\"tipoPrueba\":\"TAC\","
            + "\"prioridad\":\"URGENTE\",\"estado\":\"PENDIENTE\",\"fechaSolicitud\":null}]";
    private static final String RECHAZO = "La petición de prioridad no tiene un formato válido.";
    private static final String ERROR_CONSULTA =
            "No se han podido consultar las solicitudes pendientes. Inténtelo de nuevo más tarde.";
    private static final String EXITO = "Prioridad de la solicitud SOL-001 cambiada a URGENTE.";
    private static final String MISMA = "La solicitud SOL-001 ya tiene la prioridad URGENTE.";
    private static final String NO_EXISTE = "No existe la solicitud SOL-001.";
    private static final String ERROR_CAMBIO = "No se ha podido cambiar la prioridad. Inténtelo de nuevo más tarde.";

    @Nested
    @DisplayName("HQ, HP y HU · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("HQ-PW-01 a HQ-PW-24 (each use: 01 a 09 y 17)")
        @CsvSource(delimiter = '|', value = {
                "HQ-PW-01 = HQ-DC-01 | F1 L1 | RES(200)", "HQ-PW-02 | F1 L2 | RES(400)", "HQ-PW-03 | F1 L3 | RES(500)",
                "HQ-PW-04 = HQ-DC-03 | F1 L4 | EC", "HQ-PW-05 | F1 L5 | EC", "HQ-PW-06 | F1 L6 | EC",
                "HQ-PW-07 | F1 L7 | EC", "HQ-PW-08 | F1 L8 | EC+INT",
                "HQ-PW-09 = HQ-DC-02 | F2 L1 | RES(200)", "HQ-PW-10 | F2 L2 | RES(400)", "HQ-PW-11 | F2 L3 | RES(500)",
                "HQ-PW-12 | F2 L4 | EC", "HQ-PW-13 | F2 L5 | EC", "HQ-PW-14 | F2 L6 | EC", "HQ-PW-15 | F2 L7 | EC",
                "HQ-PW-16 | F2 L8 | EC+INT",
                "HQ-PW-17 | F3 L1 | RES(200)", "HQ-PW-18 | F3 L2 | RES(400)", "HQ-PW-19 | F3 L3 | RES(500)",
                "HQ-PW-20 | F3 L4 | EC", "HQ-PW-21 | F3 L5 | EC", "HQ-PW-22 | F3 L6 | EC", "HQ-PW-23 | F3 L7 | EC",
                "HQ-PW-24 | F3 L8 | EC+INT"})
        void consultarPairwise(String id, String entradas, String esperado) {
            String[] codigos = entradas.trim().split(" ");
            int f = indice(codigos[0]);
            HttpClientFalso http = servidorConsulta(codigos[1]);
            ClienteGestionPrioridadesHttp cliente = new ClienteGestionPrioridadesHttp(URL, http);

            comprobarRespuesta(id, esperado, () -> cliente.consultarPendientes(FILTRO[f]), switch (esperado.trim()) {
                case "RES(200)" -> new ResultadoConsultaPrioridades(true, "Se han encontrado 2 solicitudes pendientes.", DOS);
                case "RES(400)" -> new ResultadoConsultaPrioridades(false, RECHAZO, List.of());
                default -> new ResultadoConsultaPrioridades(false, ERROR_CONSULTA, List.of());
            });
            comprobarPeticion(id, http, "GET", URL + RUTA_CONSULTA[f], "");
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("HP-PW-01 a HP-PW-32 (each use: 01 a 09, 17 y 25)")
        @CsvSource(delimiter = '|', value = {
                "HP-PW-01 = HP-DC-02 | Y1 L1 | RES(200)", "HP-PW-02 | Y1 L2 | RES(400)", "HP-PW-03 | Y1 L3 | RES(404)",
                "HP-PW-04 | Y1 L4 | RES(500)", "HP-PW-05 = HP-DC-01 | Y1 L5 | EC", "HP-PW-06 | Y1 L6 | EC",
                "HP-PW-07 | Y1 L7 | EC", "HP-PW-08 | Y1 L8 | EC+INT",
                "HP-PW-09 | Y2 L1 | RES(200)", "HP-PW-10 | Y2 L2 | RES(400)", "HP-PW-11 | Y2 L3 | RES(404)",
                "HP-PW-12 | Y2 L4 | RES(500)", "HP-PW-13 | Y2 L5 | EC", "HP-PW-14 | Y2 L6 | EC", "HP-PW-15 | Y2 L7 | EC",
                "HP-PW-16 | Y2 L8 | EC+INT",
                "HP-PW-17 | Y3 L1 | RES(200)", "HP-PW-18 | Y3 L2 | RES(400)", "HP-PW-19 | Y3 L3 | RES(404)",
                "HP-PW-20 | Y3 L4 | RES(500)", "HP-PW-21 | Y3 L5 | EC", "HP-PW-22 | Y3 L6 | EC", "HP-PW-23 | Y3 L7 | EC",
                "HP-PW-24 | Y3 L8 | EC+INT",
                "HP-PW-25 | Y4 L1 | NPE", "HP-PW-26 | Y4 L2 | NPE", "HP-PW-27 | Y4 L3 | NPE", "HP-PW-28 | Y4 L4 | NPE",
                "HP-PW-29 | Y4 L5 | NPE", "HP-PW-30 | Y4 L6 | NPE", "HP-PW-31 | Y4 L7 | NPE", "HP-PW-32 | Y4 L8 | NPE"})
        void cambiarPairwise(String id, String entradas, String esperado) {
            String[] codigos = entradas.trim().split(" ");
            int y = indice(codigos[0]);
            HttpClientFalso http = servidorCambio(codigos[1]);
            ClienteGestionPrioridadesHttp cliente = new ClienteGestionPrioridadesHttp(URL, http);

            if (esperado.trim().equals("NPE")) {
                assertThrows(NullPointerException.class, () -> cliente.cambiarPrioridad(DATOS[y]), id);
                assertEquals(0, http.peticiones.size(), id + ": no debe enviar nada");
                return;
            }
            comprobarRespuesta(id, esperado, () -> cliente.cambiarPrioridad(DATOS[y]), switch (esperado.trim()) {
                case "RES(200)" -> new ResultadoCambioPrioridad(true, EXITO);
                case "RES(400)" -> new ResultadoCambioPrioridad(false, MISMA);
                case "RES(404)" -> new ResultadoCambioPrioridad(false, NO_EXISTE);
                default -> new ResultadoCambioPrioridad(false, ERROR_CAMBIO);
            });
            comprobarPeticion(id, http, "PUT", URL + RUTA_CAMBIO[y], CUERPO_CAMBIO[y]);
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
            String url = URLS[indice(codigos[0])];
            HttpClientFalso http = codigos[1].equals("H1") ? servidorConsulta("L1") : null;

            if (esperado.trim().equals("NPE")) {
                assertThrows(NullPointerException.class, () -> new ClienteGestionPrioridadesHttp(url, http), id);
                return;
            }
            ClienteGestionPrioridadesHttp cliente = new ClienteGestionPrioridadesHttp(url, http);
            if (esperado.trim().equals("EC")) {
                assertThrows(ErrorComunicacionException.class, () -> cliente.consultarPendientes(null), id);
                return;
            }
            assertEquals(new ResultadoConsultaPrioridades(true, "Se han encontrado 2 solicitudes pendientes.", DOS),
                    cliente.consultarPendientes(null), id);
            comprobarPeticion(id, http, "GET", URL + "/solicitudes/prioridades", "");
        }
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
        assertEquals(cuerpo, http.cuerpos.get(0), id + ": cuerpo enviado");
    }

    /** L1 a L8 de la consulta (apartado 4.9). */
    private static HttpClientFalso servidorConsulta(String respuesta) {
        HttpClientFalso http = new HttpClientFalso();
        switch (respuesta) {
            case "L1" -> responder(http, 200, "{\"correcto\":true,\"mensaje\":\"Se han encontrado 2 solicitudes "
                    + "pendientes.\",\"solicitudes\":" + LISTA_JSON + "}");
            case "L2" -> responder(http, 400, "{\"correcto\":false,\"mensaje\":\"" + RECHAZO + "\",\"solicitudes\":[]}");
            case "L3" -> responder(http, 500, "{\"correcto\":false,\"mensaje\":\"" + ERROR_CONSULTA
                    + "\",\"solicitudes\":[]}");
            case "L4" -> responder(http, 200, "null");
            case "L5" -> responder(http, 200, "");
            case "L6" -> responder(http, 404, "Not found");
            case "L7" -> http.falloRed = new IOException("Servidor no disponible");
            default -> http.interrupcion = new InterruptedException("interrumpido");
        }
        return http;
    }

    /** L1 a L8 del cambio (apartado 4.9). */
    private static HttpClientFalso servidorCambio(String respuesta) {
        HttpClientFalso http = new HttpClientFalso();
        switch (respuesta) {
            case "L1" -> responder(http, 200, "{\"correcto\":true,\"mensaje\":\"" + EXITO + "\"}");
            case "L2" -> responder(http, 400, "{\"correcto\":false,\"mensaje\":\"" + MISMA + "\"}");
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

    private static int indice(String codigo) {
        return Integer.parseInt(codigo.substring(1)) - 1;
    }
}
