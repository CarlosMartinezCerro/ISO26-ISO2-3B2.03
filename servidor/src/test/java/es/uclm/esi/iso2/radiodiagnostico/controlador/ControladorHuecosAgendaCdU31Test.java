package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaMedico;
import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaMedicoRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.BloqueoHueco;
import es.uclm.esi.iso2.radiodiagnostico.cita.BloqueoHuecoRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosBloqueoHueco;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoHueco;
import es.uclm.esi.iso2.radiodiagnostico.cita.Hueco;
import es.uclm.esi.iso2.radiodiagnostico.cita.HuecosAgenda;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioHuecosAgenda;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioHuecosAgendaImpl;
import es.uclm.esi.iso2.radiodiagnostico.prueba.RegistroMedicosSimulado;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas del controlador del CdU31 diseñadas en {@code docs/testing/CdU31-diseno-pruebas.md}
 * (unidades CH y CK). Usa el servicio real con repositorios en memoria y reloj fijo (15/03/2027 10:00).
 * Agenda de 00000001R el 16/03/2027 de 09:00 a 11:00 en SALA-1, con una cita a las 09:00 y el hueco
 * de las 09:30 bloqueado.
 */
@DisplayName("CdU31 · Controlador de huecos de agenda")
class ControladorHuecosAgendaCdU31Test {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDate HOY = LocalDate.of(2027, 3, 15);
    private static final LocalDate DIA = HOY.plusDays(1);
    private static final String MEDICO = "00000001R";
    private static final String FECHA = "2027-03-16";

    private static ControladorHuecosAgenda controlador() {
        AgendaMedicoRepositorioEnMemoria agendas = new AgendaMedicoRepositorioEnMemoria();
        agendas.guardar(new AgendaMedico(MEDICO, DIA, LocalTime.of(9, 0), LocalTime.of(11, 0), "SALA-1"));
        CitaRepositorioEnMemoria citas = new CitaRepositorioEnMemoria();
        citas.guardar(new Cita("CITA-1", "SOL-1", "FICTICIO-001", "TAC", DIA.atTime(9, 0), "SALA-1",
                EstadoCita.ASIGNADA));
        BloqueoHuecoRepositorioEnMemoria bloqueos = new BloqueoHuecoRepositorioEnMemoria();
        bloqueos.guardar(new BloqueoHueco(MEDICO, DIA, LocalTime.of(9, 30), "SALA-1", "Mantenimiento"));
        return new ControladorHuecosAgenda(new ServicioHuecosAgendaImpl(agendas, citas, bloqueos,
                new RegistroMedicosSimulado(), Clock.fixed(HOY.atTime(10, 0).atZone(ZONA).toInstant(), ZONA)));
    }

    /** Ejecuta una operación con los valores del apartado 4.3 y devuelve la respuesta. */
    private static ControladorHuecosAgenda.Respuesta ejecutar(String operacion, String dni, String fecha,
                                                              String hora, String motivo) {
        ControladorHuecosAgenda controlador = controlador();
        return switch (operacion) {
            case "CONSULTAR" -> controlador.consultarHuecos(dni, fecha);
            case "BLOQUEAR" -> controlador.bloquearHueco(dni, fecha, hora,
                    "SIN_DATOS".equals(motivo) ? null : new DatosBloqueoHueco(motivo));
            case "DESBLOQUEAR" -> controlador.desbloquearHueco(dni, fecha, hora);
            default -> throw new IllegalArgumentException(operacion);
        };
    }

    @Nested
    @DisplayName("CH · Each use: cada código HTTP")
    class EachUse {

        @ParameterizedTest(name = "{0} · {1} {2} {3} {4} {5} → {6}")
        @CsvSource({
                "CH-EU-01, CONSULTAR,   00000001R, 2027-03-16, -,     -,          200",
                "CH-EU-02, BLOQUEAR,    00000001R, 2027-03-16, 10:00, Avería,     200",
                "CH-EU-03, DESBLOQUEAR, 00000001R, 2027-03-16, 09:30, -,          200",
                "CH-EU-04, CONSULTAR,   '',        2027-03-16, -,     -,          400",
                "CH-EU-05, CONSULTAR,   12345678Z, 2027-03-16, -,     -,          403",
                "CH-EU-06, CONSULTAR,   00000001R, 2027-03-17, -,     -,          404",
                "CH-EU-07, BLOQUEAR,    00000001R, 2027-03-16, 09:00, Avería,     409",   // con cita
                "CH-EU-08, BLOQUEAR,    00000001R, 2027-03-16, 09:30, Avería,     409",   // ya bloqueado
                "CH-EU-09, DESBLOQUEAR, 00000001R, 2027-03-16, 10:00, -,          409",   // no bloqueado
                "CH-EU-10, BLOQUEAR,    00000001R, 2027-03-16, 10:00, SIN_DATOS,  400",   // cuerpo null
        })
        @DisplayName("CH · 200, 400, 403, 404 y 409 (apartado 6.3)")
        void eachUse(String id, String operacion, String dni, String fecha, String hora, String motivo,
                     int codigo) {
            ControladorHuecosAgenda.Respuesta respuesta = ejecutar(operacion, dni, fecha, hora, motivo);

            assertEquals(codigo, respuesta.codigo(), id + ": " + respuesta.resultado().mensaje());
            assertEquals(codigo == 200, respuesta.resultado().correcto(), id);
            if (codigo == 200) {
                assertEquals(4, respuesta.resultado().huecos().size(), id);
            } else {
                assertTrue(respuesta.resultado().huecos().isEmpty(), id);
            }
        }

        @Test
        @DisplayName("CH-EU-11 · fallo inesperado del servicio → 500 con mensaje genérico")
        void errorInterno() {
            ServicioHuecosAgenda roto = new ServicioHuecosAgenda() {
                @Override
                public HuecosAgenda consultarHuecos(String dniMedico, LocalDate fecha) {
                    throw new IllegalStateException("conexión perdida con la base de datos");
                }

                @Override
                public Hueco bloquearHueco(String dniMedico, LocalDate fecha, LocalTime hora, String motivo) {
                    throw new IllegalStateException("conexión perdida");
                }

                @Override
                public Hueco desbloquearHueco(String dniMedico, LocalDate fecha, LocalTime hora) {
                    throw new IllegalStateException("conexión perdida");
                }
            };

            ControladorHuecosAgenda.Respuesta respuesta = new ControladorHuecosAgenda(roto).consultarHuecos(MEDICO, FECHA);

            assertEquals(500, respuesta.codigo());
            assertEquals(ControladorHuecosAgenda.ERROR_INTERNO, respuesta.resultado().mensaje());
        }
    }

    @Nested
    @DisplayName("CH · Valores límite del texto de la petición")
    class ValoresLimite {

        @ParameterizedTest(name = "{0} · fecha «{1}» → {2}")
        @CsvSource({
                "CH-VL-01, 2027-03-16,   200",
                "CH-VL-02, ' 2027-03-16 ', 200",
                "CH-VL-03, 16/03/2027,   400",
                "CH-VL-04, 2027-02-30,   400",
                "CH-VL-05, '',           400",
        })
        @DisplayName("CH · fecha aaaa-mm-dd")
        void fecha(String id, String fecha, int codigo) {
            assertEquals(codigo, ejecutar("CONSULTAR", MEDICO, fecha, null, null).codigo(), id);
        }

        @ParameterizedTest(name = "{0} · hora «{1}» → {2}")
        @CsvSource({
                "CH-VL-06, 10:00,    200",
                "CH-VL-07, 9:00,     400",   // falta el cero
                "CH-VL-08, 10:00:00, 400",   // con segundos
                "CH-VL-09, 24:00,    400",
                "CH-VL-10, 10:60,    400",
                "CH-VL-11, '',       400",
                "CH-VL-12, ' 10:00 ', 200",
        })
        @DisplayName("CH · hora HH:mm")
        void hora(String id, String hora, int codigo) {
            assertEquals(codigo, ejecutar("BLOQUEAR", MEDICO, FECHA, hora, "Avería").codigo(), id);
        }
    }

    @Nested
    @DisplayName("CH · Decisiones y mensajes")
    class Decisiones {

        @Test
        @DisplayName("CH-DC-01 · consultar resume los huecos por estado")
        void resumen() {
            ControladorHuecosAgenda.Respuesta respuesta = ejecutar("CONSULTAR", MEDICO, FECHA, null, null);

            assertEquals("Huecos de 00000001R el 16/03/2027: 4 huecos (2 libres, 1 ocupados, 1 bloqueados).",
                    respuesta.resultado().mensaje());
        }

        @Test
        @DisplayName("CH-DC-02 · bloquear devuelve la agenda actualizada con el hueco bloqueado")
        void bloquearDevuelveAgenda() {
            ControladorHuecosAgenda.Respuesta respuesta = ejecutar("BLOQUEAR", MEDICO, FECHA, "10:30", " Avería ");

            assertEquals("Hueco de las 10:30 bloqueado: Avería.", respuesta.resultado().mensaje());
            assertEquals(List.of(EstadoHueco.OCUPADO, EstadoHueco.BLOQUEADO, EstadoHueco.LIBRE,
                    EstadoHueco.BLOQUEADO), respuesta.resultado().huecos().stream().map(Hueco::estado).toList());
        }

        @Test
        @DisplayName("CH-DC-03 · desbloquear devuelve la agenda con el hueco libre")
        void desbloquearDevuelveAgenda() {
            ControladorHuecosAgenda.Respuesta respuesta = ejecutar("DESBLOQUEAR", MEDICO, FECHA, "09:30", null);

            assertEquals("Hueco de las 09:30 desbloqueado.", respuesta.resultado().mensaje());
            assertEquals(EstadoHueco.LIBRE, respuesta.resultado().huecos().get(1).estado());
        }

        @Test
        @DisplayName("CH-DC-04 · los rechazos no incluyen agenda")
        void rechazoSinAgenda() {
            ControladorHuecosAgenda.Respuesta respuesta = ejecutar("DESBLOQUEAR", MEDICO, FECHA, null, null);

            assertEquals(400, respuesta.codigo());
            assertFalse(respuesta.resultado().correcto());
            assertEquals(null, respuesta.resultado().agenda());
        }
    }

    @Nested
    @DisplayName("CK · Constructor")
    class Constructor {

        @Test
        @DisplayName("CK-EU-01 · servicio nulo → NullPointerException")
        void servicioNulo() {
            assertThrows(NullPointerException.class, () -> new ControladorHuecosAgenda(null));
        }
    }
}
