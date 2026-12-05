package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteConsultaEstado;
import es.uclm.esi.iso2.radiodiagnostico.cita.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoConsultaAgenda;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoConsultaSolicitudes;
import es.uclm.esi.iso2.radiodiagnostico.cita.SolicitudMedico;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaConsultarEstado;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU14, unidades CS, CA y CC. Diseño: docs/testing/CdU14-diseno-pruebas.md.
 * La vista y el cliente son dobles hechos a mano (apartados 4.6 a 4.8). Datos ficticios (RGPD).
 */
@DisplayName("CdU14 · ControladorConsultarEstadoImpl")
class ControladorConsultarEstadoImplCdU14Test {

    private static final String[] DNI = {"00000001R", " 00000001R ", null, "", " "};
    private static final String[] ESTADO = {null, "PENDIENTE"};
    private static final LocalDate[] DESDE = {LocalDate.of(2026, 12, 1), null};
    private static final LocalDate[] HASTA = {LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 2),
            LocalDate.of(2026, 11, 30), null};

    private static final List<SolicitudMedico> SOLICITUDES = List.of(
            new SolicitudMedico("REP-1-1", "SEGUIMIENTO", "FICTICIO-001", "Ecografía", "ORDINARIO",
                    LocalDate.of(2026, 12, 15), "PENDIENTE"),
            new SolicitudMedico("REP-2-1", "SEGUIMIENTO", "FICTICIO-002", "Resonancia", "URGENTE",
                    LocalDate.of(2026, 12, 15), "PENDIENTE"));
    private static final List<CitaPaciente> CITAS = List.of(
            new CitaPaciente("A2", "SOL-A2", "FICTICIO-002", "Radiografía", LocalDateTime.of(2026, 12, 1, 8, 0),
                    "SALA-RX-1", "ASIGNADA"),
            new CitaPaciente("A5", "SOL-A5", "FICTICIO-005", "Radiografía", LocalDateTime.of(2026, 12, 1, 19, 30),
                    "SALA-RX-2", "CONFIRMADA"));
    private static final String RECHAZO_SOLICITUDES = "Solo un médico puede consultar el estado de sus solicitudes.";
    private static final String RECHAZO_AGENDA = "La fecha hasta debe ser igual o posterior a la fecha desde.";

    @Nested
    @DisplayName("CS, CA y CC · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CS-EU-01 a CS-EU-09")
        @CsvSource(delimiter = '|', value = {
                "CS-EU-01 = CS-DC-02 = CS-MC-03 | D2 E1 C1 | TABLA(2)",
                "CS-EU-02 = CS-PW-06 = CS-DC-05 | D1 E2 C2 | VACIA+MENSAJE",
                "CS-EU-03 = CS-PW-11 = CS-DC-04 | D1 E1 C3 | VACIA+ERROR(servidor)",
                "CS-EU-04 = CS-PW-16 | D1 E1 C4 | SIN_CONEXION",
                "CS-EU-05 = CS-PW-21 = CS-DC-03 | D1 E1 C5 | SIN_CONEXION",
                "CS-EU-06 = CS-PW-26 | D1 E1 C6 | IAE",
                "CS-EU-07 = CS-PW-03 = CS-DC-01 = CS-MC-01 | D3 E1 C1 | MEDICO_VACIO",
                "CS-EU-08 = CS-PW-04 = CS-MC-02 | D4 E1 C1 | MEDICO_VACIO",
                "CS-EU-09 = CS-PW-05 | D5 E1 C1 | MEDICO_VACIO"})
        void solicitudesEachUse(String id, String entradas, String esperado) {
            comprobarSolicitudes(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CA-EU-01 a CA-EU-09")
        @CsvSource(delimiter = '|', value = {
                "CA-EU-01 = CA-PW-01 = CA-DC-02 = CA-MC-03 | F1 T1 C1 | TABLA(2)",
                "CA-EU-02 = CA-PW-06 = CA-DC-06 | F1 T2 C2 | VACIA+MENSAJE",
                "CA-EU-03 = CA-PW-09 = CA-DC-05 | F1 T1 C3 | VACIA+ERROR(servidor)",
                "CA-EU-04 = CA-PW-13 | F1 T1 C4 | SIN_CONEXION",
                "CA-EU-05 = CA-PW-17 = CA-DC-04 | F1 T1 C5 | SIN_CONEXION",
                "CA-EU-06 = CA-PW-21 | F1 T1 C6 | IAE",
                "CA-EU-07 = CA-DC-01 = CA-MC-01 | F2 T1 C1 | INCOMPLETAS",
                "CA-EU-08 = CA-PW-04 = CA-MC-02 | F1 T4 C1 | INCOMPLETAS",
                "CA-EU-09 = CA-PW-03 = CA-DC-03 | F1 T3 C1 | INVERTIDAS"})
        void agendaEachUse(String id, String entradas, String esperado) {
            comprobarAgenda(id, entradas, esperado);
        }
    }

    @Nested
    @DisplayName("CS, CA y CC · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CS-PW-01 a CS-PW-30")
        @CsvFileSource(resources = "/cdu14/cs-pairwise.csv", delimiter = '|')
        void solicitudesPairwise(String id, String entradas, String esperado) {
            comprobarSolicitudes(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CA-PW-01 a CA-PW-24")
        @CsvFileSource(resources = "/cdu14/ca-pairwise.csv", delimiter = '|')
        void agendaPairwise(String id, String entradas, String esperado) {
            comprobarAgenda(id, entradas, esperado);
        }

        @Test
        @DisplayName("CC-PW-01: constructor correcto")
        void constructorCorrecto() {
            VistaFalsa vista = new VistaFalsa();
            vista.dni = "00000001R";
            new ControladorConsultarEstadoImpl(vista, new ClienteFalso("C1")).consultarSolicitudes();

            assertEquals(SOLICITUDES, vista.solicitudes);
        }

        @Test
        @DisplayName("CC-PW-02: el cliente es obligatorio")
        void clienteNulo() {
            assertThrows(NullPointerException.class, () -> new ControladorConsultarEstadoImpl(new VistaFalsa(), null));
        }

        @Test
        @DisplayName("CC-PW-03: la vista es obligatoria")
        void vistaNula() {
            assertThrows(NullPointerException.class, () -> new ControladorConsultarEstadoImpl(null,
                    new ClienteFalso("C1")));
        }

        @Test
        @DisplayName("CC-PW-04: ambos son obligatorios")
        void ambosNulos() {
            assertThrows(NullPointerException.class, () -> new ControladorConsultarEstadoImpl(null, null));
        }
    }

    /** D: DNI de la vista; E: estado de la vista; C: respuesta del cliente (apartado 4.6). */
    private static void comprobarSolicitudes(String id, String entradas, String esperado) {
        String[] codigos = entradas.trim().split(" ");
        VistaFalsa vista = new VistaFalsa();
        vista.dni = DNI[indice(codigos[0])];
        vista.estado = ESTADO[indice(codigos[1])];
        ClienteFalso cliente = new ClienteFalso(codigos[2]);
        ControladorConsultarEstado controlador = new ControladorConsultarEstadoImpl(vista, cliente);

        if (esperado.trim().equals("IAE")) {
            assertThrows(IllegalArgumentException.class, controlador::consultarSolicitudes, id);
            return;
        }
        controlador.consultarSolicitudes();

        if (esperado.trim().equals("MEDICO_VACIO")) {
            assertEquals(List.of(ControladorConsultarEstadoImpl.MENSAJE_MEDICO_VACIO), vista.errores, id);
            assertEquals(0, cliente.llamadas, id + ": no debe llamar al cliente");
            return;
        }
        comprobarPantalla(id, esperado, vista, vista.solicitudes, SOLICITUDES, "No hay solicitudes.",
                RECHAZO_SOLICITUDES);
        assertEquals(List.of("00000001R"), cliente.dnis, id + ": el cliente recibe el DNI recortado, una vez");
        assertEquals(vista.estado, cliente.estado, id + ": el cliente recibe el estado de la vista");
    }

    /** F y T: fechas de la vista; C: respuesta del cliente (apartado 4.7). */
    private static void comprobarAgenda(String id, String entradas, String esperado) {
        String[] codigos = entradas.trim().split(" ");
        VistaFalsa vista = new VistaFalsa();
        vista.desde = DESDE[indice(codigos[0])];
        vista.hasta = HASTA[indice(codigos[1])];
        ClienteFalso cliente = new ClienteFalso(codigos[2]);
        ControladorConsultarEstado controlador = new ControladorConsultarEstadoImpl(vista, cliente);

        if (esperado.trim().equals("IAE")) {
            assertThrows(IllegalArgumentException.class, controlador::consultarAgenda, id);
            return;
        }
        controlador.consultarAgenda();

        if (esperado.trim().equals("INCOMPLETAS") || esperado.trim().equals("INVERTIDAS")) {
            String mensaje = esperado.trim().equals("INCOMPLETAS")
                    ? ControladorConsultarEstadoImpl.MENSAJE_FECHAS_INCOMPLETAS
                    : ControladorConsultarEstadoImpl.MENSAJE_FECHAS_INVERTIDAS;
            assertEquals(List.of(mensaje), vista.errores, id);
            assertEquals(0, cliente.llamadas, id + ": no debe llamar al cliente");
            return;
        }
        comprobarPantalla(id, esperado, vista, vista.citas, CITAS, "No hay citas entre esas fechas.", RECHAZO_AGENDA);
        assertEquals(List.of(List.of(vista.desde, vista.hasta)), cliente.fechas,
                id + ": el cliente recibe las fechas sin cambios, una vez");
    }

    /** Lo que muestra la vista según la salida esperada (apartado 4.8). */
    private static void comprobarPantalla(String id, String esperado, VistaFalsa vista, List<?> tabla,
                                          List<?> dos, String vacia, String rechazo) {
        switch (esperado.trim()) {
            case "TABLA(2)" -> {
                assertEquals(dos, tabla, id);
                assertEquals(List.of(), vista.mensajes, id);
                assertEquals(List.of(), vista.errores, id);
            }
            case "VACIA+MENSAJE" -> {
                assertEquals(List.of(), tabla, id);
                assertEquals(List.of(vacia), vista.mensajes, id);
                assertEquals(List.of(), vista.errores, id);
            }
            case "VACIA+ERROR(servidor)" -> {
                assertEquals(List.of(), tabla, id);
                assertEquals(List.of(rechazo), vista.errores, id);
            }
            case "SIN_CONEXION" -> {
                assertNull(tabla, id + ": la tabla no cambia");
                assertEquals(List.of(ControladorConsultarEstadoImpl.MENSAJE_SIN_CONEXION), vista.errores, id);
            }
            default -> throw new AssertionError(id + ": resultado esperado desconocido: " + esperado);
        }
    }

    private static int indice(String codigo) {
        return Integer.parseInt(codigo.substring(1)) - 1;
    }

    private static final class VistaFalsa implements VistaConsultarEstado {
        String dni;
        String estado;
        LocalDate desde;
        LocalDate hasta;
        List<SolicitudMedico> solicitudes;
        List<CitaPaciente> citas;
        final List<String> mensajes = new ArrayList<>();
        final List<String> errores = new ArrayList<>();

        @Override
        public String obtenerDniMedico() {
            return dni;
        }

        @Override
        public String obtenerEstado() {
            return estado;
        }

        @Override
        public void mostrarSolicitudes(List<SolicitudMedico> lista) {
            solicitudes = lista;
        }

        @Override
        public LocalDate obtenerDesde() {
            return desde;
        }

        @Override
        public LocalDate obtenerHasta() {
            return hasta;
        }

        @Override
        public void mostrarAgenda(List<CitaPaciente> lista) {
            citas = lista;
        }

        @Override
        public void mostrarMensaje(String mensaje) {
            mensajes.add(mensaje);
        }

        @Override
        public void mostrarError(String mensaje) {
            errores.add(mensaje);
        }
    }

    /** Responde según C (apartados 4.6 y 4.7) y guarda lo que recibe. */
    private static final class ClienteFalso implements ClienteConsultaEstado {
        private final String respuesta;
        int llamadas;
        final List<String> dnis = new ArrayList<>();
        String estado;
        final List<List<LocalDate>> fechas = new ArrayList<>();

        ClienteFalso(String respuesta) {
            this.respuesta = respuesta;
        }

        @Override
        public ResultadoConsultaSolicitudes consultarSolicitudes(String dniMedico, String estadoPedido) {
            llamadas++;
            dnis.add(dniMedico);
            estado = estadoPedido;
            return switch (respuesta) {
                case "C1" -> new ResultadoConsultaSolicitudes(true, "Se han encontrado 2 solicitudes.", SOLICITUDES);
                case "C2" -> new ResultadoConsultaSolicitudes(true, "No hay solicitudes.", List.of());
                case "C3" -> new ResultadoConsultaSolicitudes(false, RECHAZO_SOLICITUDES, List.of());
                case "C4" -> throw new ErrorComunicacionException("Servidor no disponible", null);
                case "C5" -> null;
                default -> throw new IllegalArgumentException("fallo no previsto");
            };
        }

        @Override
        public ResultadoConsultaAgenda consultarAgenda(LocalDate desde, LocalDate hasta) {
            llamadas++;
            fechas.add(List.of(desde, hasta));
            return switch (respuesta) {
                case "C1" -> new ResultadoConsultaAgenda(true, "Se han encontrado 2 citas.", CITAS);
                case "C2" -> new ResultadoConsultaAgenda(true, "No hay citas entre esas fechas.", List.of());
                case "C3" -> new ResultadoConsultaAgenda(false, RECHAZO_AGENDA, List.of());
                case "C4" -> throw new ErrorComunicacionException("Servidor no disponible", null);
                case "C5" -> null;
                default -> throw new IllegalArgumentException("fallo no previsto");
            };
        }
    }
}
