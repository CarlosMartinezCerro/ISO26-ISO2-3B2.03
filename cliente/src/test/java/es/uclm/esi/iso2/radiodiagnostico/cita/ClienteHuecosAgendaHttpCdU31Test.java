package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas del cliente HTTP del CdU31 diseñadas en {@code docs/testing/CdU31-diseno-pruebas.md}
 * (unidades HH y HK). Se usa {@link HttpClientFalso}: no hay red.
 */
@DisplayName("CdU31 · Cliente HTTP de huecos de agenda")
class ClienteHuecosAgendaHttpCdU31Test {

    private static final LocalDate DIA = LocalDate.of(2027, 3, 16);
    private static final LocalTime DIEZ = LocalTime.of(10, 0);
    private static final String URL = "http://localhost:7070";
    private static final String RESPUESTA_OK = "{\"correcto\":true,\"mensaje\":\"Huecos\","
            + "\"agenda\":{\"dniMedico\":\"00000001R\",\"fecha\":\"2027-03-16\",\"horaInicio\":\"09:00:00\","
            + "\"horaFin\":\"10:00:00\",\"sala\":\"SALA-1\"},"
            + "\"huecos\":[{\"horaInicio\":\"09:00:00\",\"horaFin\":\"09:30:00\",\"estado\":\"OCUPADO\","
            + "\"idCita\":\"CITA-1\",\"motivo\":null},"
            + "{\"horaInicio\":\"09:30:00\",\"horaFin\":\"10:00:00\",\"estado\":\"BLOQUEADO\",\"idCita\":null,"
            + "\"motivo\":\"Avería\",\"campoNuevo\":1}]}";
    private static final String RESPUESTA_ERROR = "{\"correcto\":false,\"mensaje\":\"El hueco ya está bloqueado.\","
            + "\"agenda\":null,\"huecos\":[]}";

    /** Ejecuta la operación P del apartado 4.4 con un cliente que usa el HttpClient falso. */
    private static ResultadoHuecosAgenda llamar(String operacion, HttpClientFalso http, String url) {
        ClienteHuecosAgendaHttp cliente = new ClienteHuecosAgendaHttp(url, http);
        return switch (operacion) {
            case "CONSULTAR" -> cliente.consultarHuecos("00000001R", DIA);
            case "BLOQUEAR" -> cliente.bloquearHueco("00000001R", DIA, DIEZ, "Avería");
            case "DESBLOQUEAR" -> cliente.desbloquearHueco("00000001R", DIA, DIEZ);
            default -> throw new IllegalArgumentException(operacion);
        };
    }

    @Nested
    @DisplayName("HH · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0} · {1} → {2} {3}")
        @CsvSource({
                "HH-EU-01, CONSULTAR,   GET,    /medicos/00000001R/agenda/2027-03-16/huecos",
                "HH-EU-02, BLOQUEAR,    POST,   /medicos/00000001R/agenda/2027-03-16/huecos/10%3A00/bloqueo",
                "HH-EU-03, DESBLOQUEAR, DELETE, /medicos/00000001R/agenda/2027-03-16/huecos/10%3A00/bloqueo",
        })
        @DisplayName("HH · cada operación usa su método y su ruta y lee la respuesta (apartado 6.4)")
        void operacion(String id, String operacion, String metodo, String ruta) {
            HttpClientFalso http = new HttpClientFalso();
            http.cuerpo = RESPUESTA_OK;

            ResultadoHuecosAgenda resultado = llamar(operacion, http, URL + "/");

            assertEquals(metodo, http.peticiones.get(0).method(), id);
            assertEquals(URL + ruta, http.peticiones.get(0).uri().toString(), id);
            assertTrue(resultado.correcto(), id);
            assertEquals("SALA-1", resultado.agenda().sala(), id);
            assertEquals(List.of(new Hueco(LocalTime.of(9, 0), LocalTime.of(9, 30), "OCUPADO", "CITA-1", null),
                    new Hueco(LocalTime.of(9, 30), DIEZ, "BLOQUEADO", null, "Avería")), resultado.huecos(), id);
        }

        @Test
        @DisplayName("HH-EU-04 · bloquear envía el motivo en JSON")
        void cuerpoBloquear() {
            HttpClientFalso http = new HttpClientFalso();
            http.cuerpo = RESPUESTA_OK;

            llamar("BLOQUEAR", http, URL);

            assertEquals("{\"motivo\":\"Avería\"}", http.cuerpos.get(0));
            assertEquals("application/json", http.peticiones.get(0).headers().firstValue("Content-Type").orElse(""));
        }

        @Test
        @DisplayName("HH-EU-05 · un rechazo del servidor llega como resultado no correcto")
        void rechazo() {
            HttpClientFalso http = new HttpClientFalso();
            http.codigo = 409;
            http.cuerpo = RESPUESTA_ERROR;

            ResultadoHuecosAgenda resultado = llamar("BLOQUEAR", http, URL);

            assertFalse(resultado.correcto());
            assertEquals("El hueco ya está bloqueado.", resultado.mensaje());
            assertTrue(resultado.huecos().isEmpty());
        }
    }

    @Nested
    @DisplayName("HH · Decisiones: errores de comunicación y argumentos")
    class Decisiones {

        @ParameterizedTest(name = "{0} · {1}")
        @CsvSource({
                "HH-DC-01, CONSULTAR",
                "HH-DC-02, BLOQUEAR",
                "HH-DC-03, DESBLOQUEAR",
        })
        @DisplayName("HH · sin red → ErrorComunicacionException")
        void sinRed(String id, String operacion) {
            HttpClientFalso http = new HttpClientFalso();
            http.falloRed = new IOException("sin red");
            assertThrows(ErrorComunicacionException.class, () -> llamar(operacion, http, URL), id);
        }

        @Test
        @DisplayName("HH-DC-04 · petición interrumpida → ErrorComunicacionException y el hilo queda marcado")
        void interrumpida() {
            HttpClientFalso http = new HttpClientFalso();
            http.interrupcion = new InterruptedException();
            assertThrows(ErrorComunicacionException.class, () -> llamar("CONSULTAR", http, URL));
            assertTrue(Thread.interrupted());
        }

        @ParameterizedTest(name = "{0} · cuerpo «{1}»")
        @CsvSource({ "HH-DC-05, null", "HH-DC-06, '{esto no es json'" })
        @DisplayName("HH · respuesta vacía o no JSON → ErrorComunicacionException")
        void respuestaInvalida(String id, String cuerpo) {
            HttpClientFalso http = new HttpClientFalso();
            http.cuerpo = cuerpo;
            assertThrows(ErrorComunicacionException.class, () -> llamar("CONSULTAR", http, URL), id);
        }

        @Test
        @DisplayName("HH-DC-07 · URL sin esquema → ErrorComunicacionException sin enviar nada")
        void urlInvalida() {
            HttpClientFalso http = new HttpClientFalso();
            assertThrows(ErrorComunicacionException.class, () -> llamar("CONSULTAR", http, "localhost 7070"));
            assertTrue(http.peticiones.isEmpty());
        }

        @Test
        @DisplayName("HH-MC-01/02/03 · DNI null, fecha null u hora null → IllegalArgumentException sin enviar nada")
        void argumentos() {
            HttpClientFalso http = new HttpClientFalso();
            ClienteHuecosAgendaHttp cliente = new ClienteHuecosAgendaHttp(URL, http);

            assertThrows(IllegalArgumentException.class, () -> cliente.consultarHuecos(null, DIA));
            assertThrows(IllegalArgumentException.class, () -> cliente.consultarHuecos("00000001R", null));
            assertThrows(IllegalArgumentException.class, () -> cliente.bloquearHueco("00000001R", DIA, null, "M"));
            assertThrows(IllegalArgumentException.class, () -> cliente.desbloquearHueco("00000001R", DIA, null));
            assertTrue(http.peticiones.isEmpty());
        }

        @Test
        @DisplayName("HH-CJ-01 · el DNI se codifica en la ruta")
        void dniCodificado() {
            assertEquals("/medicos/0000%201R/agenda/2027-03-16/huecos", ClienteHuecosAgendaHttp.ruta("0000 1R", DIA));
        }
    }

    @Nested
    @DisplayName("HK · Constructores")
    class Constructores {

        @Test
        @DisplayName("HK-EU-01 · URL o HttpClient nulos → NullPointerException")
        void nulos() {
            assertThrows(NullPointerException.class, () -> new ClienteHuecosAgendaHttp(null));
            assertThrows(NullPointerException.class, () -> new ClienteHuecosAgendaHttp(URL, null));
        }

        @Test
        @DisplayName("HK-EU-02 · el constructor con solo la URL crea su propio HttpClient")
        void soloUrl() {
            ClienteHuecosAgendaHttp cliente = new ClienteHuecosAgendaHttp(URL);
            assertThrows(IllegalArgumentException.class, () -> cliente.consultarHuecos(null, DIA));
        }
    }
}
