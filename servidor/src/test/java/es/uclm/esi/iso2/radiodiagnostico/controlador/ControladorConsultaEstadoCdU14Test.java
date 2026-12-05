package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosConsultaInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoConsultaAgenda;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoConsultaSolicitudes;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioConsultaEstado;
import es.uclm.esi.iso2.radiodiagnostico.cita.SolicitudMedico;
import es.uclm.esi.iso2.radiodiagnostico.prueba.UsuarioNoMedicoException;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU14, unidades KS, KA y KC. Diseño: docs/testing/CdU14-diseno-pruebas.md.
 * El servicio es un doble hecho a mano que responde según S (apartado 4.5).
 */
@DisplayName("CdU14 · ControladorConsultaEstado")
class ControladorConsultaEstadoCdU14Test {

    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 2);
    private static final SolicitudMedico SOLICITUD_1 = new SolicitudMedico("REP-1-1", SolicitudMedico.SEGUIMIENTO,
            "FICTICIO-001", "Ecografía", PrioridadSolicitud.ORDINARIO, LocalDate.of(2026, 12, 15),
            EstadoSolicitud.PENDIENTE);
    private static final SolicitudMedico SOLICITUD_2 = new SolicitudMedico("REP-2-1", SolicitudMedico.SEGUIMIENTO,
            "FICTICIO-002", "Resonancia", PrioridadSolicitud.URGENTE, LocalDate.of(2026, 12, 15),
            EstadoSolicitud.PENDIENTE);
    private static final Cita CITA_1 = new Cita("A2", "SOL-A2", "FICTICIO-002", "Radiografía",
            LocalDateTime.of(2026, 12, 1, 8, 0), "SALA-RX-1", EstadoCita.ASIGNADA);
    private static final Cita CITA_2 = new Cita("A6", "SOL-A6", "FICTICIO-006", "Radiografía",
            LocalDateTime.of(2026, 12, 2, 0, 0), "SALA-RX-1", EstadoCita.ASIGNADA);

    @Nested
    @DisplayName("KS, KA y KC · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("KS-EU-01 a KS-EU-05: respuestas del servicio")
        @CsvSource(delimiter = '|', value = {
                "KS-EU-01 = KS-DC-03 | S1 | true  | Se han encontrado 2 solicitudes.",
                "KS-EU-02 = KS-DC-02 | S2 | true  | Se ha encontrado 1 solicitud.",
                "KS-EU-03 = KS-DC-01 | S3 | true  | No hay solicitudes.",
                "KS-EU-04            | S4 | false | El campo dniMedico es obligatorio.",
                "KS-EU-05            | S5 | false | Solo un médico puede consultar el estado de sus solicitudes."})
        void solicitudesEachUse(String id, String respuesta, boolean correcto, String mensaje) {
            ServicioFalso servicio = new ServicioFalso(respuesta);
            ControladorConsultaEstado controlador = new ControladorConsultaEstado(servicio);

            ResultadoConsultaSolicitudes resultado =
                    controlador.consultarSolicitudes("00000001R", EstadoSolicitud.PENDIENTE);

            List<SolicitudMedico> lista = switch (respuesta) {
                case "S1" -> List.of(SOLICITUD_1, SOLICITUD_2);
                case "S2" -> List.of(SOLICITUD_1);
                default -> List.of();
            };
            assertEquals(new ResultadoConsultaSolicitudes(correcto, mensaje, lista), resultado, id);
            assertEquals("00000001R", servicio.dniRecibido, id + ": el DNI llega sin cambios");
            assertEquals(EstadoSolicitud.PENDIENTE, servicio.estadoRecibido, id + ": el estado llega sin cambios");
        }

        @Test
        @DisplayName("KS-EU-06: fallo de la base de datos (la ruta responde 500)")
        void solicitudesFalloDeLaBaseDeDatos() {
            ControladorConsultaEstado controlador = new ControladorConsultaEstado(new ServicioFalso("S6"));

            assertThrows(IllegalStateException.class, () -> controlador.consultarSolicitudes("00000001R", null));
        }

        @Test
        @DisplayName("KS-EU-07: fallo no previsto")
        void solicitudesFalloNoPrevisto() {
            ControladorConsultaEstado controlador = new ControladorConsultaEstado(new ServicioFalso("S7"));

            assertThrows(IllegalArgumentException.class, () -> controlador.consultarSolicitudes("00000001R", null));
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("KA-EU-01 a KA-EU-04: respuestas del servicio")
        @CsvSource(delimiter = '|', value = {
                "KA-EU-01 = KA-DC-03 | S1 | true  | Se han encontrado 2 citas.",
                "KA-EU-02 = KA-DC-02 | S2 | true  | Se ha encontrado 1 cita.",
                "KA-EU-03 = KA-DC-01 | S3 | true  | No hay citas entre esas fechas.",
                "KA-EU-04            | S4 | false | La fecha hasta debe ser igual o posterior a la fecha desde."})
        void agendaEachUse(String id, String respuesta, boolean correcto, String mensaje) {
            ServicioFalso servicio = new ServicioFalso(respuesta);
            ControladorConsultaEstado controlador = new ControladorConsultaEstado(servicio);

            ResultadoConsultaAgenda resultado = controlador.consultarAgenda(DESDE, HASTA);

            List<Cita> lista = switch (respuesta) {
                case "S1" -> List.of(CITA_1, CITA_2);
                case "S2" -> List.of(CITA_1);
                default -> List.of();
            };
            assertEquals(new ResultadoConsultaAgenda(correcto, mensaje, lista), resultado, id);
            assertEquals(DESDE, servicio.desdeRecibido, id + ": desde llega sin cambios");
            assertEquals(HASTA, servicio.hastaRecibido, id + ": hasta llega sin cambios");
        }

        @Test
        @DisplayName("KA-EU-05: fallo de la base de datos (la ruta responde 500)")
        void agendaFalloDeLaBaseDeDatos() {
            ControladorConsultaEstado controlador = new ControladorConsultaEstado(new ServicioFalso("S5"));

            assertThrows(IllegalStateException.class, () -> controlador.consultarAgenda(DESDE, HASTA));
        }

        @Test
        @DisplayName("KA-EU-06: fallo no previsto")
        void agendaFalloNoPrevisto() {
            ControladorConsultaEstado controlador = new ControladorConsultaEstado(new ServicioFalso("S6"));

            assertThrows(IllegalArgumentException.class, () -> controlador.consultarAgenda(DESDE, HASTA));
        }

        @Test
        @DisplayName("KC-EU-01: constructor correcto")
        void constructorCorrecto() {
            assertNotNull(new ControladorConsultaEstado(new ServicioFalso("S1")));
        }

        @Test
        @DisplayName("KC-EU-02: el servicio es obligatorio")
        void servicioObligatorio() {
            assertThrows(NullPointerException.class, () -> new ControladorConsultaEstado(null));
        }
    }

    /**
     * Servicio que responde según S. En KS: S1 dos, S2 una, S3 ninguna, S4 DI, S5 UNM, S6 ISE, S7 IAE.
     * En KA: S1 dos, S2 una, S3 ninguna, S4 DI, S5 ISE, S6 IAE.
     */
    private static final class ServicioFalso implements ServicioConsultaEstado {
        private final String respuesta;
        String dniRecibido;
        EstadoSolicitud estadoRecibido;
        LocalDate desdeRecibido;
        LocalDate hastaRecibido;

        ServicioFalso(String respuesta) {
            this.respuesta = respuesta;
        }

        @Override
        public List<SolicitudMedico> consultarSolicitudes(String dniMedico, EstadoSolicitud estado) {
            dniRecibido = dniMedico;
            estadoRecibido = estado;
            return switch (respuesta) {
                case "S1" -> List.of(SOLICITUD_1, SOLICITUD_2);
                case "S2" -> List.of(SOLICITUD_1);
                case "S3" -> List.of();
                case "S4" -> throw new DatosConsultaInvalidosException("El campo dniMedico es obligatorio.");
                case "S5" -> throw new UsuarioNoMedicoException(
                        "Solo un médico puede consultar el estado de sus solicitudes.");
                case "S6" -> throw new IllegalStateException("detalle interno");
                default -> throw new IllegalArgumentException("fallo no previsto");
            };
        }

        @Override
        public List<Cita> consultarAgenda(LocalDate desde, LocalDate hasta) {
            desdeRecibido = desde;
            hastaRecibido = hasta;
            return switch (respuesta) {
                case "S1" -> List.of(CITA_1, CITA_2);
                case "S2" -> List.of(CITA_1);
                case "S3" -> List.of();
                case "S4" -> throw new DatosConsultaInvalidosException(
                        "La fecha hasta debe ser igual o posterior a la fecha desde.");
                case "S5" -> throw new IllegalStateException("detalle interno");
                default -> throw new IllegalArgumentException("fallo no previsto");
            };
        }
    }
}
