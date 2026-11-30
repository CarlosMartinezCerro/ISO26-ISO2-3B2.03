package es.uclm.esi.iso2.radiodiagnostico.prueba;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.http.HttpRequest;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas de {@link ClienteSeguimientosHttp#consultarSeguimientos} (unidad HC de
 * {@code docs/testing/CdU11-diseno-pruebas.md}, apartado 7.6), con el {@link HttpClientFalso}
 * del CdU13.
 */
@DisplayName("CdU11 · Cliente HTTP de la consulta (diseño de pruebas)")
class ClienteSeguimientosHttpConsultaCdU11Test {

    private static final String URL = "http://localhost:7070";

    private static final String H1 = """
            {"correcto":true,"mensaje":"Se ha encontrado 1 prueba de seguimiento periódica.",
             "seguimientos":[{"idSolicitud":"SEG-1","dniPaciente":"12345678Z",
               "dniMedico":"00000001R","tipoPrueba":"TAC","indicacionClinica":"Indicación ficticia",
               "prioridad":"URGENTE","periodicidad":"Cada 2 semanas","fechaInicio":"2027-01-31",
               "fechaFin":"2027-02-28","repeticionesTotales":2,"repeticionesCitadas":1,
               "proximaFecha":"2027-02-28","estado":"EN_CURSO",
               "repeticiones":[
                 {"id":"SEG-1-1","idSolicitudSeguimiento":"SEG-1","numero":1,
                  "fechaPrevista":"2027-01-31","estado":"CITADA"},
                 {"id":"SEG-1-2","idSolicitudSeguimiento":"SEG-1","numero":2,
                  "fechaPrevista":"2027-02-28","estado":"PENDIENTE_CITA"}]}]}
            """;
    private static final String H2 = """
            {"correcto":true,
             "mensaje":"El paciente 12345678Z no tiene pruebas de seguimiento periódicas.",
             "seguimientos":[]}
            """;
    private static final String H3 = """
            {"correcto":false,"mensaje":"El DNI del paciente es obligatorio.","seguimientos":[]}
            """;

    private final HttpClientFalso http = new HttpClientFalso();

    @AfterEach
    void limpiarInterrupcion() {
        Thread.interrupted();
    }
    @Nested
    @DisplayName("HC · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0} · {1} {2}")
        @CsvSource({
            "HC-PW-01, Q1, H1",  "HC-PW-02, Q1, H2",  "HC-PW-03, Q1, H3",  "HC-PW-04, Q1, H4",
            "HC-PW-05, Q1, H5",  "HC-PW-06, Q1, H6",  "HC-PW-07, Q1, H7",  "HC-PW-08, Q1, H8",
            "HC-PW-10, Q1, H10", "HC-PW-11, Q1, H11", "HC-PW-12, Q1, H12",
            "HC-PW-13, Q2, H1",  "HC-PW-14, Q2, H2",  "HC-PW-15, Q2, H3",  "HC-PW-16, Q2, H4",
            "HC-PW-17, Q2, H5",  "HC-PW-18, Q2, H6",  "HC-PW-19, Q2, H7",  "HC-PW-20, Q2, H8",
            "HC-PW-22, Q2, H10", "HC-PW-23, Q2, H11", "HC-PW-24, Q2, H12",
            "HC-PW-25, Q3, H1",  "HC-PW-26, Q3, H2",  "HC-PW-27, Q3, H3",  "HC-PW-28, Q3, H4",
            "HC-PW-29, Q3, H5",  "HC-PW-30, Q3, H6",  "HC-PW-31, Q3, H7",  "HC-PW-32, Q3, H8",
            "HC-PW-34, Q3, H10", "HC-PW-35, Q3, H11", "HC-PW-36, Q3, H12"
        })
        @DisplayName("HC · pairwise del DNI y la respuesta del servidor")
        void pairwise(String id, String q, String h) {
            prepararRespuesta(h);
            ClienteSeguimientosHttp cliente = new ClienteSeguimientosHttp(URL, http);

            switch (h) {
                case "H1" -> {
                    ResultadoConsultaSeguimientos r = cliente.consultarSeguimientos(dni(q));
                    assertTrue(r.correcto());
                    assertEquals("Se ha encontrado 1 prueba de seguimiento periódica.", r.mensaje());
                    SeguimientoPeriodico s = r.seguimientos().get(0);
                    assertEquals("SEG-1", s.idSolicitud());
                    assertEquals(PrioridadSeguimiento.URGENTE, s.prioridad());
                    assertEquals(LocalDate.of(2027, 2, 28), s.proximaFecha());
                    assertEquals(1, s.repeticionesCitadas());
                    assertEquals(2, s.repeticiones().size());
                    assertEquals("CITADA", s.repeticiones().get(0).estado());
                }
                case "H2" -> {
                    ResultadoConsultaSeguimientos r = cliente.consultarSeguimientos(dni(q));
                    assertTrue(r.correcto());
                    assertEquals(List.of(), r.seguimientos());
                }
                case "H3" -> {
                    ResultadoConsultaSeguimientos r = cliente.consultarSeguimientos(dni(q));
                    assertFalse(r.correcto());
                    assertEquals("El DNI del paciente es obligatorio.", r.mensaje());
                }
                default -> {
                    assertThrows(ErrorComunicacionException.class, () -> cliente.consultarSeguimientos(dni(q)));
                    assertEquals("H12".equals(h), Thread.currentThread().isInterrupted(),
                            "solo H12 deja el hilo interrumpido");
                }
            }
            comprobarPeticion(q);
        }
    }

    @Nested
    @DisplayName("HC · Posibles fallos")
    class PosiblesFallos {

        @ParameterizedTest(name = "{0} ⚠ PF-1 · {1} H9")
        @CsvSource({"HC-PW-09, Q1", "HC-PW-21, Q2", "HC-PW-33, Q3"})
        @DisplayName("HC ⚠ PF-1 · Un cuerpo «null» con 200 es un error de comunicación")
        void posibleFalloCuerpoNulo(String id, String q) {
            prepararRespuesta("H9");

            assertThrows(ErrorComunicacionException.class,
                    () -> new ClienteSeguimientosHttp(URL, http).consultarSeguimientos(dni(q)));
            comprobarPeticion(q);
        }

        @Test
        @DisplayName("HC-PF-01 ⚠ PF-2 · Una URL sin http:// es un error de comunicación")
        void posibleFalloUrlSinEsquema() {
            ClienteSeguimientosHttp cliente = new ClienteSeguimientosHttp("localhost:7070", http);

            assertThrows(ErrorComunicacionException.class, () -> cliente.consultarSeguimientos("12345678Z"));
        }
    }

    /** Una sola petición GET a /seguimientos con la consulta del código Q y Accept JSON. */
    private void comprobarPeticion(String q) {
        assertEquals(1, http.peticiones.size());
        HttpRequest peticion = http.peticiones.get(0);
        assertEquals("GET", peticion.method());
        assertEquals("/seguimientos", peticion.uri().getPath());
        assertEquals(consulta(q), peticion.uri().getRawQuery());
        assertEquals(List.of("application/json"), peticion.headers().allValues("Accept"));
    }

    private void prepararRespuesta(String h) {
        switch (h) {
            case "H1" -> responder(200, H1);
            case "H2" -> responder(200, H2);
            case "H3" -> responder(400, H3);
            case "H4" -> responder(199, H2);
            case "H5" -> responder(201, H2);
            case "H6" -> responder(399, H3);
            case "H7" -> responder(401, H3);
            case "H8" -> responder(500, "Error interno");
            case "H9" -> responder(200, "null");
            case "H10" -> responder(200, "<html>Página no encontrada</html>");
            case "H11" -> http.falloRed = new IOException("Conexión rechazada");
            case "H12" -> http.interrupcion = new InterruptedException("Cancelada");
            default -> throw new IllegalArgumentException(h);
        }
    }

    private void responder(int codigo, String cuerpo) {
        http.codigo = codigo;
        http.cuerpo = cuerpo;
    }

    private static String dni(String q) {
        return switch (q) {
            case "Q1" -> "12345678Z";
            case "Q2" -> null;
            case "Q3" -> "12 34&x";
            default -> throw new IllegalArgumentException(q);
        };
    }

    private static String consulta(String q) {
        return switch (q) {
            case "Q1" -> "dniPaciente=12345678Z";
            case "Q2" -> "dniPaciente=";
            case "Q3" -> "dniPaciente=12+34%26x";
            default -> throw new IllegalArgumentException(q);
        };
    }
}
