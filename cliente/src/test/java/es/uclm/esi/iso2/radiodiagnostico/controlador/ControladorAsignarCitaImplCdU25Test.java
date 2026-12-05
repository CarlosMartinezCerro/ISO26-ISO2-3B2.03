package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteCitas;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosAsignacionCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoAsignacion;
import es.uclm.esi.iso2.radiodiagnostico.cita.SolicitudPendiente;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaAsignarCita;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU25, unidades KA, KC y KK (ControladorAsignarCitaImpl). Diseño: docs/testing/CdU25-diseno-pruebas.md.
 * La vista y el cliente HTTP se sustituyen por dobles.
 */
@DisplayName("CdU25 · ControladorAsignarCitaImpl")
class ControladorAsignarCitaImplCdU25Test {

    private static final DatosAsignacionCita V1 =
            new DatosAsignacionCita("SOL-001", LocalDateTime.of(2026, 12, 3, 9, 30), "SALA-RX-1");
    private static final List<SolicitudPendiente> PENDIENTES =
            List.of(new SolicitudPendiente("SOL-002", "01234567L", "TAC", "URGENTE"));
    private static final String MENSAJE_OK = "Cita asignada para la solicitud SOL-001 el 2026-12-03T09:30 en SALA-RX-1.";
    private static final String MENSAJE_RECHAZO = "La sala SALA-RX-1 ya está ocupada el 2026-12-03T09:30.";

    @Nested
    @DisplayName("KA · Pairwise (= producto cartesiano)")
    class AsignarCita {

        @ParameterizedTest(name = "{0}")
        @DisplayName("KA-PW-01 a KA-PW-10")
        @CsvSource(delimiter = '|', value = {
                "KA-PW-01 | V1 C1 | EXITO_Y_RECARGA",
                "KA-PW-02 | V1 C2 | RECHAZO",
                "KA-PW-03 | V1 C3 | SIN_CONEXION",
                "KA-PW-04 (PF-5) | V1 C4 | SIN_CONEXION",
                "KA-PW-05 | V1 C5 | EXITO_Y_SIN_CONEXION",
                "KA-PW-06 | V2 C1 | SIN_DATOS",
                "KA-PW-07 | V2 C2 | SIN_DATOS",
                "KA-PW-08 | V2 C3 | SIN_DATOS",
                "KA-PW-09 | V2 C4 | SIN_DATOS",
                "KA-PW-10 | V2 C5 | SIN_DATOS"})
        void asignarCita(String id, String entradas, String esperado) {
            String[] v = entradas.split(" ");
            VistaFalsa vista = new VistaFalsa();
            vista.datos = v[0].equals("V1") ? V1 : null;
            ClienteFalso cliente = new ClienteFalso(v[1]);

            new ControladorAsignarCitaImpl(vista, cliente).asignarCita();

            switch (esperado) {
                case "EXITO_Y_RECARGA" -> {
                    assertEquals(MENSAJE_OK, vista.exito, id);
                    assertNull(vista.error, id);
                    assertSame(PENDIENTES, vista.solicitudes, id);
                }
                case "EXITO_Y_SIN_CONEXION" -> {
                    assertEquals(MENSAJE_OK, vista.exito, id);
                    assertEquals(ControladorAsignarCitaImpl.MENSAJE_SIN_CONEXION, vista.error, id);
                    assertNull(vista.solicitudes, id);
                }
                case "RECHAZO" -> soloError(vista, MENSAJE_RECHAZO, id);
                case "SIN_CONEXION" -> soloError(vista, ControladorAsignarCitaImpl.MENSAJE_SIN_CONEXION, id);
                case "SIN_DATOS" -> {
                    soloError(vista, ControladorAsignarCitaImpl.MENSAJE_SIN_DATOS, id);
                    assertEquals(0, cliente.llamadasAsignar, id + ": no debe llamar al servidor");
                }
                default -> fail(esperado);
            }
            if (v[0].equals("V1")) {
                assertSame(V1, cliente.datosRecibidos, id);
            }
        }
    }

    @Nested
    @DisplayName("KC y KK · Each use y pairwise")
    class CargarYConstruir {

        @ParameterizedTest(name = "{0}")
        @DisplayName("KC-EU-01 a KC-EU-03: cargar las solicitudes pendientes")
        @CsvSource(delimiter = '|', value = {"KC-EU-01 | L1", "KC-EU-02 | L2", "KC-EU-03 | L3"})
        void cargarSolicitudes(String id, String respuesta) {
            VistaFalsa vista = new VistaFalsa();
            ClienteFalso cliente = new ClienteFalso("C1");
            cliente.pendientes = switch (respuesta) {
                case "L1" -> PENDIENTES;
                case "L2" -> List.of();
                default -> null;
            };

            new ControladorAsignarCitaImpl(vista, cliente).cargarSolicitudes();

            if (respuesta.equals("L3")) {
                soloError(vista, ControladorAsignarCitaImpl.MENSAJE_SIN_CONEXION, id);
            } else {
                assertSame(cliente.pendientes, vista.solicitudes, id);
                assertNull(vista.error, id);
            }
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("KK-PW-02 a KK-PW-04: la vista y el cliente son obligatorios")
        @CsvSource(delimiter = '|', value = {"KK-PW-02 | V N", "KK-PW-03 | N V", "KK-PW-04 | N N"})
        void dependenciasObligatorias(String id, String entradas) {
            String[] v = entradas.split(" ");
            VistaAsignarCita vista = v[0].equals("V") ? new VistaFalsa() : null;
            ClienteCitas cliente = v[1].equals("V") ? new ClienteFalso("C1") : null;
            assertThrows(NullPointerException.class, () -> new ControladorAsignarCitaImpl(vista, cliente), id);
        }
    }

    private static void soloError(VistaFalsa vista, String mensaje, String id) {
        assertEquals(mensaje, vista.error, id);
        assertNull(vista.exito, id);
        assertNull(vista.solicitudes, id + ": no debe recargar la tabla");
    }

    private static final class VistaFalsa implements VistaAsignarCita {
        DatosAsignacionCita datos;
        List<SolicitudPendiente> solicitudes;
        String exito;
        String error;

        @Override
        public void mostrarSolicitudes(List<SolicitudPendiente> solicitudes) {
            this.solicitudes = solicitudes;
        }

        @Override
        public DatosAsignacionCita obtenerDatos() {
            return datos;
        }

        @Override
        public void mostrarExito(String mensaje) {
            exito = mensaje;
        }

        @Override
        public void mostrarError(String mensaje) {
            error = mensaje;
        }
    }

    /**
     * C1 asigna; C2 rechaza; C3 sin conexión; C4 devuelve null; C5 asigna, pero la recarga falla.
     * Si {@code pendientes} es null, cargar las solicitudes falla por la conexión.
     */
    private static final class ClienteFalso implements ClienteCitas {
        private final String respuesta;
        List<SolicitudPendiente> pendientes = PENDIENTES;
        DatosAsignacionCita datosRecibidos;
        int llamadasAsignar;

        ClienteFalso(String respuesta) {
            this.respuesta = respuesta;
        }

        @Override
        public List<SolicitudPendiente> obtenerSolicitudesPendientes() {
            if (pendientes == null || respuesta.equals("C5")) {
                throw new ErrorComunicacionException("Servidor caído", new IOException());
            }
            return pendientes;
        }

        @Override
        public ResultadoAsignacion asignarCita(DatosAsignacionCita datos) {
            llamadasAsignar++;
            datosRecibidos = datos;
            return switch (respuesta) {
                case "C1", "C5" -> new ResultadoAsignacion(true, MENSAJE_OK);
                case "C2" -> new ResultadoAsignacion(false, MENSAJE_RECHAZO);
                case "C3" -> throw new ErrorComunicacionException("Servidor caído", new IOException());
                default -> null;
            };
        }

        @Override
        public List<CitaPaciente> consultarCitas() {
            return List.of();
        }
    }
}
