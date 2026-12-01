package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteCitas;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosAsignacionCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoAsignacion;
import es.uclm.esi.iso2.radiodiagnostico.cita.SolicitudPendiente;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaConsultarCitas;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU01 · ControladorConsultarCitasImpl")
class ControladorConsultarCitasImplCdU01Test {

    @Nested
    @DisplayName("Each use y decisiones")
    class EachUse {
        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu01/cc-each-use.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("CC-DC · presenta el resultado correspondiente")
        void presentaDatosVaciosOError(String id, String tokenRespuesta) {
            VistaFalsa vista = new VistaFalsa();
            ClienteFalso cliente = new ClienteFalso();
            if ("DATOS".equals(tokenRespuesta)) {
                cliente.citas = List.of(cita());
            } else if ("ERROR".equals(tokenRespuesta)) {
                cliente.error = true;
            }

            new ControladorConsultarCitasImpl(vista, cliente).consultarCitas();

            assertEquals(1, cliente.llamadas);
            if ("DATOS".equals(tokenRespuesta)) {
                assertEquals(List.of(cita()), vista.citas);
                assertNull(vista.mensaje);
                assertNull(vista.error);
            } else if ("VACIA".equals(tokenRespuesta)) {
                assertEquals(List.of(), vista.citas);
                assertEquals("No tienes citas programadas.", vista.mensaje);
                assertNull(vista.error);
            } else {
                assertNull(vista.citas);
                assertNull(vista.mensaje);
                assertEquals("No se ha podido realizar la consulta. Comprueba que has iniciado sesión e inténtalo de nuevo.",
                        vista.error);
            }
        }
    }

    @Nested
    @DisplayName("Constructor y conjetura de errores")
    class ErrorGuessing {
        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu01/cc-constructor.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("CC-CJ · rechaza dependencias nulas")
        void rechazaDependenciaNula(String id, String dependenciaNula) {
            VistaFalsa vista = new VistaFalsa();
            ClienteFalso cliente = new ClienteFalso();

            assertThrows(NullPointerException.class, () -> {
                if ("VISTA".equals(dependenciaNula)) {
                    new ControladorConsultarCitasImpl(null, cliente);
                } else {
                    new ControladorConsultarCitasImpl(vista, null);
                }
            });
        }

        @Test
        @DisplayName("CC-CJ-02 · un cliente que devuelve null causa NullPointerException")
        void respuestaNulaDelCliente() {
            VistaFalsa vista = new VistaFalsa();
            ClienteFalso cliente = new ClienteFalso();
            cliente.citas = null;
            ControladorConsultarCitasImpl controlador = new ControladorConsultarCitasImpl(vista, cliente);

            assertThrows(NullPointerException.class, controlador::consultarCitas);

            assertEquals(1, vista.llamadasMostrarCitas);
            assertNull(vista.error);
            assertNull(vista.mensaje);
        }
    }

    private static CitaPaciente cita() {
        return new CitaPaciente("CITA-1", "SOL-1", "12345678Z",
                "Radiografía", LocalDateTime.of(2026, 12, 1, 10, 30),
                "SALA-1", "ASIGNADA");
    }

    private static final class ClienteFalso implements ClienteCitas {
        private List<CitaPaciente> citas = List.of();
        private boolean error;
        private int llamadas;

        @Override public List<SolicitudPendiente> obtenerSolicitudesPendientes() { return List.of(); }
        @Override public ResultadoAsignacion asignarCita(DatosAsignacionCita datos) {
            return new ResultadoAsignacion(true, "ok");
        }
        @Override public List<CitaPaciente> consultarCitas() {
            llamadas++;
            if (error) {
                throw new ErrorComunicacionException("fallo simulado", null);
            }
            return citas;
        }
    }

    private static final class VistaFalsa implements VistaConsultarCitas {
        private List<CitaPaciente> citas;
        private String mensaje;
        private String error;
        private int llamadasMostrarCitas;

        @Override public void mostrarCitas(List<CitaPaciente> citas) {
            this.citas = citas;
            llamadasMostrarCitas++;
        }
        @Override public void mostrarMensaje(String mensaje) { this.mensaje = mensaje; }
        @Override public void mostrarError(String mensaje) { this.error = mensaje; }
    }
}
