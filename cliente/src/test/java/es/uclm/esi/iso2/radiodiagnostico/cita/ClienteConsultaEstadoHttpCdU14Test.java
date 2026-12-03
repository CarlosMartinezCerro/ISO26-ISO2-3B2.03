package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Supplier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU14, unidades HS, HA y HU. Diseño: docs/testing/CdU14-diseno-pruebas.md (apartado 4.9).
 * El servidor se sustituye por {@link HttpClientFalso}. Datos ficticios (RGPD).
 */
@DisplayName("CdU14 · ClienteConsultaEstadoHttp")
class ClienteConsultaEstadoHttpCdU14Test {

    private static final String URL = "http://localhost:7070";
    private static final String[] DNI = {"00000001R", "A/B C&D", null};
    private static final String[] RUTA_DNI = {"/medicos/00000001R/solicitudes", "/medicos/A%2FB%20C%26D/solicitudes"};
    private static final String[] ESTADO = {null, "PENDIENTE", "en curso"};
    private static final String[] CONSULTA_ESTADO = {"", "?estado=PENDIENTE", "?estado=en%20curso"};
    private static final LocalDate[][] FECHAS = {
            {LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 2)},
            {LocalDate.of(10000, 1, 1), LocalDate.of(10000, 1, 2)},
            {LocalDate.MIN, LocalDate.MAX}};
    private static final String[] RUTA_AGENDA = {"/agenda?desde=2026-12-01&hasta=2026-12-02",
            "/agenda?desde=%2B10000-01-01&hasta=%2B10000-01-02",
            "/agenda?desde=-999999999-01-01&hasta=%2B999999999-12-31"};
    private static final String[] URLS = {URL, URL + "/", URL + "///", null, "localhost:7070", ""};

    private static final String RECHAZO = "Solo un médico puede consultar el estado de sus solicitudes.";
    private static final String ERROR_INTERNO =
            "No se han podido consultar las solicitudes. Inténtelo de nuevo más tarde.";
    private static final SolicitudMedico SOLICITUD = new SolicitudMedico("REP-1-1", "SEGUIMIENTO", "FICTICIO-001",
            "Ecografía", "ORDINARIO", LocalDate.of(2026, 12, 15), "SEG-1", "PENDIENTE");
    private static final CitaPaciente CITA = new CitaPaciente("A2", "SOL-A2", "FICTICIO-002", "Radiografía",
            LocalDateTime.of(2026, 12, 1, 8, 0), "SALA-RX-1", "ASIGNADA");

    @Nested
    @DisplayName("HS, HA y HU · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("HS-EU-01 a HS-EU-09")
        @CsvSource(delimiter = '|', value = {
                "HS-EU-01 = HS-PW-01 = HS-DC-01 | B1 E1 L1 | RES(200)",
                "HS-EU-02 = HS-DC-02 | B2 E2 L2 | RES(400)",
                "HS-EU-03 | B1 E3 L3 | RES(500)",
                "HS-EU-04 = HS-PW-10 = HS-DC-03 | B1 E1 L4 | EC",
                "HS-EU-05 = HS-PW-13 | B1 E1 L5 | EC",
                "HS-EU-06 = HS-PW-16 | B1 E1 L6 | EC",
                "HS-EU-07 = HS-PW-19 | B1 E1 L7 | EC",
                "HS-EU-08 = HS-PW-22 | B1 E1 L8 | EC+INT",
                "HS-EU-09 | B3 E1 L1 | NPE"})
        void solicitudesEachUse(String id, String entradas, String esperado) {
            comprobarSolicitudes(id, entradas, esperado);
        }
    }

    @Nested
    @DisplayName("HS, HA y HU · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("HS-PW-01 a HS-PW-25")
        @CsvFileSource(resources = "/cdu14/hs-pairwise.csv", delimiter = '|')
        void solicitudesPairwise(String id, String entradas, String esperado) {
            comprobarSolicitudes(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("HA-PW-01 a HA-PW-24 (each use: 01 a 09 y 17)")
        @CsvSource(delimiter = '|', value = {
                "HA-PW-01 = HA-DC-01 | Y1 L1 | RES(200)", "HA-PW-02 | Y1 L2 | RES(400)",
                "HA-PW-03 | Y1 L3 | RES(500)", "HA-PW-04 = HA-DC-02 | Y1 L4 | EC", "HA-PW-05 | Y1 L5 | EC",
                "HA-PW-06 | Y1 L6 | EC", "HA-PW-07 | Y1 L7 | EC", "HA-PW-08 | Y1 L8 | EC+INT",
                "HA-PW-09 | Y2 L1 | RES(200)", "HA-PW-10 | Y2 L2 | RES(400)", "HA-PW-11 | Y2 L3 | RES(500)",
                "HA-PW-12 | Y2 L4 | EC", "HA-PW-13 | Y2 L5 | EC", "HA-PW-14 | Y2 L6 | EC", "HA-PW-15 | Y2 L7 | EC",
                "HA-PW-16 | Y2 L8 | EC+INT",
                "HA-PW-17 | Y3 L1 | RES(200)", "HA-PW-18 | Y3 L2 | RES(400)", "HA-PW-19 | Y3 L3 | RES(500)",
                "HA-PW-20 | Y3 L4 | EC", "HA-PW-21 | Y3 L5 | EC", "HA-PW-22 | Y3 L6 | EC", "HA-PW-23 | Y3 L7 | EC",
                "HA-PW-24 | Y3 L8 | EC+INT"})
        void agendaPairwise(String id, String entradas, String esperado) {
            String[] codigos = entradas.trim().split(" ");
            int y = indice(codigos[0]);
            HttpClientFalso http = servidor(codigos[1], true);
            ClienteConsultaEstadoHttp cliente = new ClienteConsultaEstadoHttp(URL, http);

            comprobarRespuesta(id, esperado, () -> cliente.consultarAgenda(FECHAS[y][0], FECHAS[y][1]),
                    switch (esperado.trim()) {
                        case "RES(200)" -> new ResultadoConsultaAgenda(true, "Se ha encontrado 1 cita.", List.of(CITA));
                        case "RES(400)" -> new ResultadoConsultaAgenda(false, RECHAZO, List.of());
                        default -> new ResultadoConsultaAgenda(false, ERROR_INTERNO, List.of());
                    });
            comprobarPeticion(id, http, URL + RUTA_AGENDA[y]);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("HU-PW-01 a HU-PW-12 (each use: 01, 02, 03, 05, 07, 09 y 11)")
        @CsvSource(delimiter = '|', value = {
                "HU-PW-01 | U1 H1 | RES(200)", "HU-PW-02 | U1 H2 | NPE",
                "HU-PW-03 | U2 H1 | RES(200)", "HU-PW-04 | U2 H2 | NPE",
                "HU-PW-05 | U3 H1 | RES(200)", "HU-PW-06 | U3 H2 | NPE",
                "HU-PW-07 | U4 H1 | NPE", "HU-PW-08 | U4 H2 | NPE",
                "HU-PW-09 | U5 H1 | EC", "HU-PW-10 | U5 H2 | NPE",
                "HU-PW-11 | U6 H1 | EC", "HU-PW-12 | U6 H2 | NPE"})
        void constructoresPairwise(String id, String entradas, String esperado) {
            String[] codigos = entradas.trim().split(" ");
            String url = URLS[indice(codigos[0])];
            HttpClientFalso http = codigos[1].equals("H1") ? servidor("L1", true) : null;

            if (esperado.trim().equals("NPE")) {
                assertThrows(NullPointerException.class, () -> new ClienteConsultaEstadoHttp(url, http), id);
                return;
            }
            ClienteConsultaEstadoHttp cliente = new ClienteConsultaEstadoHttp(url, http);
            if (esperado.trim().equals("EC")) {
                assertThrows(ErrorComunicacionException.class,
                        () -> cliente.consultarAgenda(FECHAS[0][0], FECHAS[0][1]), id);
                return;
            }
            assertEquals(new ResultadoConsultaAgenda(true, "Se ha encontrado 1 cita.", List.of(CITA)),
                    cliente.consultarAgenda(FECHAS[0][0], FECHAS[0][1]), id);
            comprobarPeticion(id, http, URL + RUTA_AGENDA[0]);
        }
    }

    /** B: DNI; E: estado; L: respuesta del servidor (apartado 4.9). */
    private static void comprobarSolicitudes(String id, String entradas, String esperado) {
        String[] codigos = entradas.trim().split(" ");
        int b = indice(codigos[0]);
        int e = indice(codigos[1]);
        HttpClientFalso http = servidor(codigos[2], false);
        ClienteConsultaEstadoHttp cliente = new ClienteConsultaEstadoHttp(URL, http);

        if (esperado.trim().equals("NPE")) {
            assertThrows(NullPointerException.class, () -> cliente.consultarSolicitudes(DNI[b], ESTADO[e]), id);
            assertEquals(0, http.peticiones.size(), id + ": no debe enviar nada");
            return;
        }
        comprobarRespuesta(id, esperado, () -> cliente.consultarSolicitudes(DNI[b], ESTADO[e]),
                switch (esperado.trim()) {
                    case "RES(200)" -> new ResultadoConsultaSolicitudes(true, "Se ha encontrado 1 solicitud.",
                            List.of(SOLICITUD));
                    case "RES(400)" -> new ResultadoConsultaSolicitudes(false, RECHAZO, List.of());
                    default -> new ResultadoConsultaSolicitudes(false, ERROR_INTERNO, List.of());
                });
        comprobarPeticion(id, http, URL + RUTA_DNI[b] + CONSULTA_ESTADO[e]);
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

    private static void comprobarPeticion(String id, HttpClientFalso http, String uri) {
        assertEquals(1, http.peticiones.size(), id + ": una petición");
        assertEquals("GET", http.peticiones.get(0).method(), id);
        assertEquals(uri, http.peticiones.get(0).uri().toString(), id);
    }

    /** Respuesta L1 a L8; en L1 y en la agenda, con campos que el cliente no usa. */
    private static HttpClientFalso servidor(String respuesta, boolean agenda) {
        String lista = agenda ? "citas" : "solicitudes";
        String elemento = agenda
                ? "{\"id\":\"A2\",\"idSolicitud\":\"SOL-A2\",\"dniPaciente\":\"FICTICIO-002\",\"tipoPrueba\":\"Radiografía\","
                        + "\"fechaHora\":\"2026-12-01T08:00:00\",\"sala\":\"SALA-RX-1\",\"estado\":\"ASIGNADA\","
                        + "\"motivoCambio\":null,\"numReprogramaciones\":0}"
                : "{\"id\":\"REP-1-1\",\"origen\":\"SEGUIMIENTO\",\"dniPaciente\":\"FICTICIO-001\","
                        + "\"tipoPrueba\":\"Ecografía\",\"prioridad\":\"ORDINARIO\",\"fechaPrevista\":\"2026-12-15\","
                        + "\"idSeguimiento\":\"SEG-1\","
                        + "\"estado\":\"PENDIENTE\",\"otro\":1}";
        String correcto = agenda ? "Se ha encontrado 1 cita." : "Se ha encontrado 1 solicitud.";
        HttpClientFalso http = new HttpClientFalso();
        switch (respuesta) {
            case "L1" -> responder(http, 200, "{\"correcto\":true,\"mensaje\":\"" + correcto + "\",\"" + lista
                    + "\":[" + elemento + "]}");
            case "L2" -> responder(http, 400, "{\"correcto\":false,\"mensaje\":\"" + RECHAZO + "\",\"" + lista
                    + "\":[]}");
            case "L3" -> responder(http, 500, "{\"correcto\":false,\"mensaje\":\"" + ERROR_INTERNO + "\",\"" + lista
                    + "\":[]}");
            case "L4" -> responder(http, 200, "null");
            case "L5" -> responder(http, 200, "");
            case "L6" -> responder(http, 404, "Not found");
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
