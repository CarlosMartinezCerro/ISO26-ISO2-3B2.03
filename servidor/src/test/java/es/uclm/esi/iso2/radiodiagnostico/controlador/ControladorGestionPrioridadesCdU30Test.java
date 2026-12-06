package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.cita.SolicitudNoPendienteException;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.DatosCambioPrioridad;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.DatosPrioridadInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ResultadoCambioPrioridad;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ResultadoConsultaPrioridades;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ServicioGestionPrioridades;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudPrueba;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU30, unidades KQ, KP y KK. Diseño: docs/testing/CdU30-diseno-pruebas.md (apartado 4.5).
 * El servicio es un doble hecho a mano que responde según S.
 */
@DisplayName("CdU30 · ControladorGestionPrioridades")
class ControladorGestionPrioridadesCdU30Test {

    private static final SolicitudPrueba UNA = solicitud("SOL-001", PrioridadSolicitud.URGENTE);
    private static final SolicitudPrueba OTRA = solicitud("SOL-002", PrioridadSolicitud.URGENTE);
    private static final DatosCambioPrioridad DATOS =
            new DatosCambioPrioridad(PrioridadSolicitud.URGENTE, "Empeoramiento clínico");

    @Nested
    @DisplayName("KQ, KP y KK · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("KQ-EU-01 a KQ-EU-03")
        @CsvSource(delimiter = '|', value = {
                "KQ-EU-01 = KQ-DC-03 | S1 | Se han encontrado 2 solicitudes pendientes.",
                "KQ-EU-02 = KQ-DC-02 | S2 | Se ha encontrado 1 solicitud pendiente.",
                "KQ-EU-03 = KQ-DC-01 | S3 | No hay solicitudes pendientes."})
        void consultarEachUse(String id, String respuesta, String mensaje) {
            ServicioFalso servicio = new ServicioFalso(respuesta);

            ResultadoConsultaPrioridades resultado =
                    new ControladorGestionPrioridades(servicio).consultarPendientes(PrioridadSolicitud.URGENTE);

            List<SolicitudPrueba> lista = switch (respuesta) {
                case "S1" -> List.of(UNA, OTRA);
                case "S2" -> List.of(UNA);
                default -> List.of();
            };
            assertEquals(new ResultadoConsultaPrioridades(true, mensaje, lista), resultado, id);
            assertEquals(PrioridadSolicitud.URGENTE, servicio.filtroRecibido, id + ": el filtro llega sin cambios");
        }

        @Test
        @DisplayName("KQ-EU-04: fallo de la base de datos (la ruta responde 500)")
        void consultarFalloDeLaBaseDeDatos() {
            assertThrows(IllegalStateException.class,
                    () -> new ControladorGestionPrioridades(new ServicioFalso("S4")).consultarPendientes(null));
        }

        @Test
        @DisplayName("KQ-EU-05: fallo no previsto")
        void consultarFalloNoPrevisto() {
            assertThrows(IllegalArgumentException.class,
                    () -> new ControladorGestionPrioridades(new ServicioFalso("S5")).consultarPendientes(null));
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("KP-EU-01 a KP-EU-03")
        @CsvSource(delimiter = '|', value = {
                "KP-EU-01 | S1 | true  | Prioridad de la solicitud SOL-001 cambiada a URGENTE.",
                "KP-EU-02 | S2 | false | La solicitud SOL-001 ya tiene la prioridad URGENTE.",
                "KP-EU-03 | S3 | false | La solicitud SOL-001 no está pendiente de cita: está CITADA."})
        void cambiarEachUse(String id, String respuesta, boolean correcto, String mensaje) {
            ServicioFalso servicio = new ServicioFalso(respuesta);

            ResultadoCambioPrioridad resultado =
                    new ControladorGestionPrioridades(servicio).cambiarPrioridad("SOL-001", DATOS);

            assertEquals(new ResultadoCambioPrioridad(correcto, mensaje), resultado, id);
            assertEquals(List.of("SOL-001", PrioridadSolicitud.URGENTE, "Empeoramiento clínico"), servicio.cambioRecibido,
                    id + ": el servicio recibe los datos sin cambios");
        }

        @Test
        @DisplayName("KP-EU-04: la solicitud no existe (la ruta responde 404)")
        void cambiarNoExiste() {
            assertThrows(SolicitudNoEncontradaException.class,
                    () -> new ControladorGestionPrioridades(new ServicioFalso("S4")).cambiarPrioridad("SOL-001", DATOS));
        }

        @Test
        @DisplayName("KP-EU-05: fallo de la base de datos (la ruta responde 500)")
        void cambiarFalloDeLaBaseDeDatos() {
            assertThrows(IllegalStateException.class,
                    () -> new ControladorGestionPrioridades(new ServicioFalso("S5")).cambiarPrioridad("SOL-001", DATOS));
        }

        @Test
        @DisplayName("KP-EU-06: fallo no previsto")
        void cambiarFalloNoPrevisto() {
            assertThrows(IllegalArgumentException.class,
                    () -> new ControladorGestionPrioridades(new ServicioFalso("S6")).cambiarPrioridad("SOL-001", DATOS));
        }

        @Test
        @DisplayName("KK-EU-01: constructor correcto")
        void constructorCorrecto() {
            assertNotNull(new ControladorGestionPrioridades(new ServicioFalso("S1")));
        }

        @Test
        @DisplayName("KK-EU-02: el servicio es obligatorio")
        void servicioObligatorio() {
            assertThrows(NullPointerException.class, () -> new ControladorGestionPrioridades(null));
        }
    }

    private static SolicitudPrueba solicitud(String id, PrioridadSolicitud prioridad) {
        return new SolicitudPrueba(id, "FICTICIO-001", "00000001R", "Radiografía", prioridad, EstadoSolicitud.PENDIENTE,
                LocalDateTime.of(2026, 12, 1, 9, 0));
    }

    /**
     * En la consulta: S1 dos, S2 una, S3 ninguna, S4 ISE, S5 IAE.
     * En el cambio: S1 cambia, S2 DI, S3 SNP, S4 SNE, S5 ISE, S6 IAE.
     */
    private static final class ServicioFalso implements ServicioGestionPrioridades {
        private final String respuesta;
        PrioridadSolicitud filtroRecibido;
        List<Object> cambioRecibido;

        ServicioFalso(String respuesta) {
            this.respuesta = respuesta;
        }

        @Override
        public List<SolicitudPrueba> consultarPendientes(PrioridadSolicitud prioridad) {
            filtroRecibido = prioridad;
            return switch (respuesta) {
                case "S1" -> List.of(UNA, OTRA);
                case "S2" -> List.of(UNA);
                case "S3" -> List.of();
                case "S4" -> throw new IllegalStateException("detalle interno");
                default -> throw new IllegalArgumentException("fallo no previsto");
            };
        }

        @Override
        public SolicitudPrueba cambiarPrioridad(String idSolicitud, PrioridadSolicitud nuevaPrioridad, String motivo) {
            cambioRecibido = List.of(idSolicitud, nuevaPrioridad, motivo);
            return switch (respuesta) {
                case "S1" -> UNA;
                case "S2" -> throw new DatosPrioridadInvalidosException("La solicitud SOL-001 ya tiene la prioridad URGENTE.");
                case "S3" -> throw new SolicitudNoPendienteException(
                        "La solicitud SOL-001 no está pendiente de cita: está CITADA.");
                case "S4" -> throw new SolicitudNoEncontradaException("No existe la solicitud SOL-001.");
                case "S5" -> throw new IllegalStateException("detalle interno");
                default -> throw new IllegalArgumentException("fallo no previsto");
            };
        }
    }
}
