package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import es.uclm.esi.iso2.radiodiagnostico.notificacion.CanalNotificacion;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU26, unidades CH, HB y CU. Diseño: docs/testing/CdU26-diseno-pruebas.md.
 * Solo están los casos que no cubre (o cubre en parte) {@link ClienteReprogramacionCitasHttpTest}.
 * El servidor es un {@link HttpClientFalso}: no hay red.
 */
@DisplayName("CdU26 · ClienteReprogramacionCitasHttp")
class ClienteReprogramacionCitasHttpCdU26Test {

    private static final String URL = "http://localhost:7070";
    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 11, 20, 12, 0);

    @Nested
    @DisplayName("CH · Each use")
    class EachUse {

        @org.junit.jupiter.api.Test
        @DisplayName("CdU6-CH-01: conserva el resultado parcial comunicado por el servidor")
        void resultadoParcial() throws Exception {
            HttpClientFalso http = servidor("H1", "{\"correcto\":true,\"mensaje\":\"Cita reprogramada; aviso no enviado.\","
                    + "\"estadoNotificacion\":\"NO_ENVIADA\"}");
            DatosReprogramacionCita datos = new DatosReprogramacionCita(
                    "CITA-SOL-001", FECHA, "Avería", CanalNotificacion.APLICACION);

            ResultadoReprogramacion resultado = new ClienteReprogramacionCitasHttp(URL, http)
                    .reprogramarCita(datos);

            assertEquals(EstadoNotificacionReprogramacion.NO_ENVIADA, resultado.estadoNotificacion());
            assertEquals("APLICACION", new com.fasterxml.jackson.databind.ObjectMapper()
                    .readTree(http.cuerpos.get(0)).get("canal").asText());
        }

        @org.junit.jupiter.api.Test
        @DisplayName("CdU6-CH-02: cuerpo de respuesta incompleto es un error de comunicación")
        void respuestaIncompleta() {
            HttpClientFalso http = servidor("H1", "{}");
            DatosReprogramacionCita datos = new DatosReprogramacionCita(
                    "CITA-SOL-001", FECHA, "Avería", CanalNotificacion.SMS);

            assertThrows(ErrorComunicacionException.class,
                    () -> new ClienteReprogramacionCitasHttp(URL, http).reprogramarCita(datos));
        }
    }

    @Nested
    @DisplayName("CH, HB y CU · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CH-PW-01 a CH-PW-21")
        @CsvSource(delimiter = '|', value = {
                "CH-PW-01 | Y1 H1 | OK",
                "CH-PW-03 | Y1 H3 | EC",
                "CH-PW-05 | Y1 H5 | EC",
                "CH-PW-07 | Y1 H7 | EC+INT",
                "CH-PW-08 | Y2 H1 | OK",
                "CH-PW-09 | Y2 H2 | RECHAZO",
                "CH-PW-10 | Y2 H3 | EC",
                "CH-PW-12 | Y2 H5 | EC",
                "CH-PW-13 | Y2 H6 | EC",
                "CH-PW-14 | Y2 H7 | EC+INT",
                "CH-PW-15 | Y3 H1 | OK",
                "CH-PW-16 | Y3 H2 | RECHAZO",
                "CH-PW-17 | Y3 H3 | EC",
                "CH-PW-19 | Y3 H5 | EC",
                "CH-PW-20 | Y3 H6 | EC",
                "CH-PW-21 | Y3 H7 | EC+INT"})
        void reprogramarPairwise(String id, String entradas, String esperado) {
            comprobarReprogramacion(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("Posible fallo PX-3: el servidor responde null al reprogramar")
        @CsvSource(delimiter = '|', value = {
                "CH-PW-04 | Y1 H4 | EC",
                "CH-PW-11 | Y2 H4 | EC",
                "CH-PW-18 | Y3 H4 | EC"})
        void posibleFalloPx3ReprogramarPairwise(String id, String entradas, String esperado) {
            comprobarReprogramacion(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("HB-PW-01 a HB-PW-21")
        @CsvSource(delimiter = '|', value = {
                "HB-PW-02 | B1 L2 | VACIA",
                "HB-PW-05 | B1 L5 | EC",
                "HB-PW-07 | B1 L7 | EC+INT",
                "HB-PW-08 | B2 L1 | LISTA",
                "HB-PW-09 | B2 L2 | VACIA",
                "HB-PW-10 | B2 L3 | EC",
                "HB-PW-12 | B2 L5 | EC",
                "HB-PW-13 | B2 L6 | EC",
                "HB-PW-14 | B2 L7 | EC+INT",
                "HB-PW-15 | B3 L1 | LISTA",
                "HB-PW-16 | B3 L2 | VACIA",
                "HB-PW-17 | B3 L3 | EC",
                "HB-PW-19 | B3 L5 | EC",
                "HB-PW-20 | B3 L6 | EC",
                "HB-PW-21 | B3 L7 | EC+INT"})
        void buscarPairwise(String id, String entradas, String esperado) {
            comprobarBusqueda(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("Posible fallo PX-3: el servidor responde null al buscar")
        @CsvSource(delimiter = '|', value = {
                "HB-PW-04 | B1 L4 | EC",
                "HB-PW-11 | B2 L4 | EC",
                "HB-PW-18 | B3 L4 | EC"})
        void posibleFalloPx3BuscarPairwise(String id, String entradas, String esperado) {
            comprobarBusqueda(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CU-PW-01 a CU-PW-12")
        @CsvSource(delimiter = '|', value = {
                "CU-PW-01 | U1 http | URL",
                "CU-PW-02 | U1 null | NPE",
                "CU-PW-03 | U2 http | URL",
                "CU-PW-04 | U2 null | NPE",
                "CU-PW-05 | U3 http | URL",
                "CU-PW-06 | U3 null | NPE",
                "CU-PW-07 | U4 http | NPE",
                "CU-PW-08 | U4 null | NPE",
                "CU-PW-10 | U5 null | NPE",
                "CU-PW-12 | U6 null | NPE"})
        void constructorPairwise(String id, String entradas, String esperado) {
            comprobarConstructor(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("Posible fallo PX-4: URL sin esquema o vacía")
        @CsvSource(delimiter = '|', value = {
                "CU-PW-09 | U5 http | EC",
                "CU-PW-11 | U6 http | EC"})
        void posibleFalloPx4Pairwise(String id, String entradas, String esperado) {
            comprobarConstructor(id, entradas, esperado);
        }
    }

    /** Y: datos (apartado 4.9); H: respuesta del servidor. */
    private static void comprobarReprogramacion(String id, String entradas, String esperado) {
        String[] codigos = entradas.trim().split(" ");
        DatosReprogramacionCita datos = switch (codigos[0]) {
            case "Y1" -> new DatosReprogramacionCita(
                    "CITA-SOL-001", FECHA, "Avería del equipo", CanalNotificacion.SMS);
            case "Y2" -> new DatosReprogramacionCita(
                    "CITA/1 A", FECHA, "Avería del equipo", CanalNotificacion.APLICACION);
            default -> new DatosReprogramacionCita(
                    "CITA-SOL-001", FECHA, "Cambio \"urgente\" de año", CanalNotificacion.SMS);
        };
        HttpClientFalso http = servidor(codigos[1], "{\"correcto\":true,\"mensaje\":\"Cita reprogramada.\","
                + "\"estadoNotificacion\":\"ENVIADA\"}");
        if (codigos[1].equals("H2")) {
            http.codigo = 400;
            http.cuerpo = "{\"correcto\":false,\"mensaje\":\"La sala ya está ocupada.\","
                    + "\"estadoNotificacion\":\"NO_APLICA\"}";
        }
        ClienteReprogramacionCitasHttp cliente = new ClienteReprogramacionCitasHttp(URL, http);

        switch (esperado) {
            case "OK" -> {
                assertEquals(new ResultadoReprogramacion(true, "Cita reprogramada.",
                        EstadoNotificacionReprogramacion.ENVIADA), cliente.reprogramarCita(datos), id);
                String ruta = datos.idCita().equals("CITA/1 A") ? "CITA%2F1%20A" : "CITA-SOL-001";
                assertEquals("POST", http.peticiones.get(0).method(), id);
                assertEquals(URL + "/citas/" + ruta + "/reprogramacion", http.peticiones.get(0).uri().toString(), id);
                assertEquals("{\"nuevaFechaHora\":\"2026-11-20T12:00:00\",\"motivo\":\""
                        + datos.motivo().replace("\"", "\\\"") + "\",\"canal\":\""
                        + datos.canal().name() + "\"}", http.cuerpos.get(0), id);
            }
            case "RECHAZO" -> assertEquals(new ResultadoReprogramacion(false, "La sala ya está ocupada.",
                            EstadoNotificacionReprogramacion.NO_APLICA),
                    cliente.reprogramarCita(datos), id);
            case "EC", "EC+INT" -> {
                assertThrows(ErrorComunicacionException.class, () -> cliente.reprogramarCita(datos), id);
                comprobarInterrupcion(id, esperado);
            }
            default -> fail(id + ": resultado esperado desconocido: " + esperado);
        }
    }

    /** B: texto (apartado 4.9); L: respuesta del servidor. */
    private static void comprobarBusqueda(String id, String entradas, String esperado) {
        String[] codigos = entradas.trim().split(" ");
        String texto = switch (codigos[0]) {
            case "B1" -> "FICTICIO-001";
            case "B2" -> "A&B C";
            default -> "";
        };
        HttpClientFalso http = servidor(codigos[1], "[{\"id\":\"CITA-SOL-001\",\"idSolicitud\":\"SOL-001\","
                + "\"dniPaciente\":\"FICTICIO-001\",\"tipoPrueba\":\"TAC\",\"fechaHora\":\"2026-11-20T12:00:00\","
                + "\"sala\":\"SALA-RX-1\",\"estado\":\"ASIGNADA\",\"motivoCambio\":\"Avería\",\"numReprogramaciones\":1}]");
        switch (codigos[1]) {
            case "L2" -> http.cuerpo = "[]";
            case "L3" -> {
                http.codigo = 500;
                http.cuerpo = "{\"error\":\"No se pudieron consultar las citas.\"}";
            }
            default -> { }
        }
        ClienteReprogramacionCitasHttp cliente = new ClienteReprogramacionCitasHttp(URL, http);

        switch (esperado) {
            case "LISTA", "VACIA" -> {
                List<CitaPaciente> citas = cliente.buscarCitas(texto);
                assertEquals(esperado.equals("VACIA") ? List.of() : List.of(new CitaPaciente("CITA-SOL-001",
                        "SOL-001", "FICTICIO-001", "TAC", FECHA, "SALA-RX-1", "ASIGNADA")), citas, id);
                String consulta = switch (codigos[0]) {
                    case "B1" -> "FICTICIO-001";
                    case "B2" -> "A%26B%20C";
                    default -> "";
                };
                assertEquals("GET", http.peticiones.get(0).method(), id);
                assertEquals(URL + "/citas/busqueda?texto=" + consulta, http.peticiones.get(0).uri().toString(), id);
            }
            case "EC", "EC+INT" -> {
                assertThrows(ErrorComunicacionException.class, () -> cliente.buscarCitas(texto), id);
                comprobarInterrupcion(id, esperado);
            }
            default -> fail(id + ": resultado esperado desconocido: " + esperado);
        }
    }

    /** U: URL (apartado 4.9); http: un doble o null. */
    private static void comprobarConstructor(String id, String entradas, String esperado) {
        String[] codigos = entradas.trim().split(" ");
        String url = switch (codigos[0]) {
            case "U1" -> URL;
            case "U2" -> URL + "/";
            case "U3" -> URL + "///";
            case "U4" -> null;
            case "U5" -> "localhost:7070";
            default -> "";
        };
        HttpClientFalso http = codigos[1].equals("null") ? null
                : servidor("H1", "{\"correcto\":true,\"mensaje\":\"Cita reprogramada.\"}");
        DatosReprogramacionCita datos = new DatosReprogramacionCita(
                "CITA-SOL-001", FECHA, "Avería del equipo", CanalNotificacion.SMS);

        switch (esperado) {
            case "NPE" -> assertThrows(NullPointerException.class, () -> new ClienteReprogramacionCitasHttp(url, http), id);
            case "URL" -> {
                new ClienteReprogramacionCitasHttp(url, http).reprogramarCita(datos);
                assertEquals(URL + "/citas/CITA-SOL-001/reprogramacion", http.peticiones.get(0).uri().toString(), id);
            }
            case "EC" -> {
                ClienteReprogramacionCitasHttp cliente = new ClienteReprogramacionCitasHttp(url, http);
                assertThrows(ErrorComunicacionException.class, () -> cliente.reprogramarCita(datos), id);
            }
            default -> fail(id + ": resultado esperado desconocido: " + esperado);
        }
    }

    /** Respuesta 200 con el cuerpo indicado, salvo en los códigos de fallo (H3 a H7 y L4 a L7). */
    private static HttpClientFalso servidor(String codigo, String cuerpoCorrecto) {
        HttpClientFalso http = new HttpClientFalso();
        http.codigo = 200;
        http.cuerpo = cuerpoCorrecto;
        switch (codigo) {
            case "H3" -> {
                http.codigo = 500;
                http.cuerpo = "Server Error";
            }
            case "H4", "L4" -> http.cuerpo = "null";
            case "H5", "L5" -> http.cuerpo = "<html>";
            case "H6", "L6" -> http.falloRed = new IOException("Conexión rechazada");
            case "H7", "L7" -> http.interrupcion = new InterruptedException("interrumpido");
            default -> { }
        }
        return http;
    }

    /** Con EC+INT el hilo debe quedar marcado como interrumpido; se limpia la marca para el resto de tests. */
    private static void comprobarInterrupcion(String id, String esperado) {
        boolean interrumpido = Thread.interrupted();
        assertEquals(esperado.equals("EC+INT"), interrumpido, id + ": marca de interrupción del hilo");
        assertTrue(!Thread.currentThread().isInterrupted(), id);
    }
}
