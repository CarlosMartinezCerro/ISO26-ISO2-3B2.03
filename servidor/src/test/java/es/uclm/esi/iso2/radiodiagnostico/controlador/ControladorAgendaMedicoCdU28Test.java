package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaDia;
import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaEnConflictoException;
import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaMedico;
import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosAgendaInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosAgendaMedico;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.FueraDeHorarioException;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioAgendaMedico;
import es.uclm.esi.iso2.radiodiagnostico.prueba.UsuarioNoMedicoException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas del controlador del servidor del CdU28 diseñadas en {@code docs/testing/CdU28-diseno-pruebas.md}
 * (unidades CA y CC). El servicio es un doble que devuelve o lanza lo que pide cada caso.
 */
@DisplayName("CdU28 · Controlador del servidor de agendas")
class ControladorAgendaMedicoCdU28Test {

    private static final LocalDate DIA = LocalDate.of(2027, 3, 16);
    private static final AgendaMedico AGENDA = new AgendaMedico("00000001R", DIA, LocalTime.of(9, 0),
            LocalTime.of(14, 0), "SALA-1");
    private static final Cita CITA = new Cita("CITA-1", "SOL-1", "FICTICIO-001", "Radiografía",
            DIA.atTime(10, 0), "SALA-1", EstadoCita.ASIGNADA);

    /** Doble del servicio: guarda los argumentos recibidos y lanza la excepción indicada. */
    static final class ServicioFalso implements ServicioAgendaMedico {
        RuntimeException fallo;
        final List<String> llamadas = new ArrayList<>();

        @Override
        public AgendaMedico definirAgenda(String dni, LocalDate fecha, LocalTime inicio, LocalTime fin, String sala) {
            llamadas.add("definir " + dni + " " + fecha + " " + inicio + " " + fin + " " + sala);
            lanzar();
            return AGENDA;
        }

        @Override
        public AgendaDia consultarAgenda(String dni, LocalDate fecha) {
            llamadas.add("consultar " + dni + " " + fecha);
            lanzar();
            return new AgendaDia(AGENDA, List.of(CITA));
        }

        @Override
        public AgendaMedico cerrarAgenda(String dni, LocalDate fecha) {
            llamadas.add("cerrar " + dni + " " + fecha);
            lanzar();
            return AGENDA;
        }

        private void lanzar() {
            if (fallo != null) {
                throw fallo;
            }
        }
    }

    static RuntimeException excepcion(String codigo) {
        return switch (codigo) {
            case "J1" -> null;
            case "J2" -> new DatosAgendaInvalidosException("Datos mal.");
            case "J3" -> new FueraDeHorarioException("Fuera de horario.");
            case "J4" -> new UsuarioNoMedicoException("No es médico.");
            case "J5" -> new AgendaNoEncontradaException("Sin agenda.");
            case "J6" -> new AgendaEnConflictoException("Conflicto.");
            case "J7" -> new IllegalStateException("Fallo de la base de datos");
            default -> throw new IllegalArgumentException(codigo);
        };
    }

    @Nested
    @DisplayName("CA · Each use: respuesta del servicio (J) → código HTTP")
    class Codigos {

        @ParameterizedTest(name = "{0} · {1} {2} → {3}")
        @CsvSource({
                "CA-EU-01, consultar, J1, 200",
                "CA-EU-02, consultar, J2, 400",
                "CA-EU-03, definir,   J3, 400",
                "CA-EU-04, definir,   J4, 403",
                "CA-EU-05, consultar, J5, 404",
                "CA-EU-06, cerrar,    J6, 409",
                "CA-EU-07, cerrar,    J7, 500",
                "CA-EU-08, definir,   J1, 200",
                "CA-EU-09, cerrar,    J1, 200",
                "CA-EU-10, consultar, J7, 500",
        })
        @DisplayName("CA · cada excepción del modelo tiene su código (apartado 6.3)")
        void codigos(String id, String operacion, String j, int codigo) {
            ServicioFalso servicio = new ServicioFalso();
            servicio.fallo = excepcion(j);
            ControladorAgendaMedico controlador = new ControladorAgendaMedico(servicio);

            ControladorAgendaMedico.Respuesta respuesta = switch (operacion) {
                case "consultar" -> controlador.consultarAgenda("00000001R", "2027-03-16");
                case "definir" -> controlador.definirAgenda("00000001R", "2027-03-16",
                        new DatosAgendaMedico("09:00", "14:00", "SALA-1"));
                default -> controlador.cerrarAgenda("00000001R", "2027-03-16");
            };

            assertEquals(codigo, respuesta.codigo(), id);
            assertEquals(codigo == 200, respuesta.resultado().correcto(), id);
            String esperado = switch (j) {
                case "J1" -> respuesta.resultado().mensaje();
                case "J7" -> ControladorAgendaMedico.ERROR_INTERNO;
                default -> servicio.fallo.getMessage();
            };
            assertEquals(esperado, respuesta.resultado().mensaje(), id);
        }

        @Test
        @DisplayName("CA-EU-11 · mensajes y contenido de las respuestas correctas")
        void mensajes() {
            ControladorAgendaMedico controlador = new ControladorAgendaMedico(new ServicioFalso());

            var consulta = controlador.consultarAgenda("00000001R", "2027-03-16").resultado();
            assertEquals("Agenda de 00000001R el 16/03/2027: 09:00-14:00 en SALA-1, 1 cita(s).", consulta.mensaje());
            assertEquals(List.of(CITA), consulta.citas());

            var definida = controlador.definirAgenda("00000001R", "2027-03-16",
                    new DatosAgendaMedico("09:00", "14:00", "SALA-1")).resultado();
            assertEquals("Agenda guardada: 00000001R el 16/03/2027 de 09:00 a 14:00 en SALA-1.", definida.mensaje());
            assertEquals(AGENDA, definida.agenda());
            assertEquals(List.of(CITA), definida.citas(), "al guardar se devuelven las citas de la franja");

            var cerrada = controlador.cerrarAgenda("00000001R", "2027-03-16").resultado();
            assertEquals("Agenda de 00000001R del 16/03/2027 cerrada.", cerrada.mensaje());
            assertEquals(List.of(), cerrada.citas());
        }
    }

    @Nested
    @DisplayName("CA · Valores límite y conjetura de errores: fecha y horas en texto")
    class Textos {

        @ParameterizedTest(name = "{0} · fecha «{1}» → {2}")
        @CsvSource({
                "CA-VL-01, 2027-03-16,     200",
                "CA-VL-02, ' 2027-03-16 ', 200",   // se recortan los espacios
                "CA-VL-03, NULO,           400",
                "CA-VL-04, '',             400",
                "CA-VL-05, 16/03/2027,     400",   // formato del usuario, no el de la API
                "CA-VL-06, 2027-02-29,     400",   // 2027 no es bisiesto
                "CA-VL-07, 2028-02-29,     200",   // 2028 sí
                "CA-VL-08, 2027-13-01,     400",
        })
        @DisplayName("CA · fecha aaaa-mm-dd (apartado 4.3)")
        void fecha(String id, String fecha, int codigo) {
            ServicioFalso servicio = new ServicioFalso();
            var respuesta = new ControladorAgendaMedico(servicio).consultarAgenda("00000001R", nulo(fecha));

            assertEquals(codigo, respuesta.codigo(), id);
            assertEquals(codigo == 200 ? 1 : 0, servicio.llamadas.size(), id + ": solo se llama al servicio si es válida");
        }

        @ParameterizedTest(name = "{0} · {1}-{2} → {3}")
        @CsvSource({
                "CA-VL-09, 09:00,    14:00,   200",
                "CA-VL-10, ' 09:00', 14:00,   200",
                "CA-VL-11, 9:00,     14:00,   400",   // una sola cifra en la hora
                "CA-VL-12, 09:00:00, 14:00,   400",   // con segundos
                "CA-VL-13, 24:00,    14:00,   400",
                "CA-VL-14, 23:59,    14:00,   200",   // la hora es válida; la franja la valida el servicio
                "CA-VL-15, 09:60,    14:00,   400",
                "CA-VL-16, NULO,     14:00,   400",
                "CA-VL-17, 09:00,    '',      400",
                "CA-VL-18, 09.00,    14:00,   400",
        })
        @DisplayName("CA · horas HH:mm (apartado 4.3)")
        void horas(String id, String inicio, String fin, int codigo) {
            inicio = nulo(inicio);
            fin = nulo(fin);
            ServicioFalso servicio = new ServicioFalso();
            var respuesta = new ControladorAgendaMedico(servicio).definirAgenda("00000001R", "2027-03-16",
                    new DatosAgendaMedico(inicio, fin, "SALA-1"));

            assertEquals(codigo, respuesta.codigo(), id);
            if (codigo == 200) {
                assertEquals("definir 00000001R 2027-03-16 " + inicio.trim() + " " + fin + " SALA-1",
                        servicio.llamadas.get(0), id);
            } else {
                assertEquals(List.of(), servicio.llamadas, id);
                assertNull(respuesta.resultado().agenda(), id);
            }
        }

        @Test
        @DisplayName("CA-DC-01 · sin cuerpo (datos null) → 400 sin llamar al servicio")
        void sinDatos() {
            ServicioFalso servicio = new ServicioFalso();
            var respuesta = new ControladorAgendaMedico(servicio).definirAgenda("00000001R", "2027-03-16", null);

            assertEquals(400, respuesta.codigo());
            assertEquals("Faltan los datos de la agenda.", respuesta.resultado().mensaje());
            assertEquals(List.of(), servicio.llamadas);
        }
    }

    /** En las tablas, NULO representa el valor null (una celda vacía sin comillas también es null). */
    private static String nulo(String texto) {
        return "NULO".equals(texto) ? null : texto;
    }

    @Test
    @DisplayName("CC-EU-01 · el servicio es obligatorio")
    void constructor() {
        assertThrows(NullPointerException.class, () -> new ControladorAgendaMedico(null));
    }
}
