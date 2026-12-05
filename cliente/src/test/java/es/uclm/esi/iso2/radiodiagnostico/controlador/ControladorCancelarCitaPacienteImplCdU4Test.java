package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteCancelacionCitasPaciente;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosCancelacionCitaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.cita.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoCancelacion;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaCancelarCitaPaciente;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU4, unidades CA y CC, con vista y cliente falsos. Diseño: docs/testing/CdU4-diseno-pruebas.md
 * (4.4 y 7.2): producto cartesiano de datos (V) × confirmación (F) × respuesta del cliente (K).
 */
@DisplayName("CdU4 · ControladorCancelarCitaPacienteImpl")
class ControladorCancelarCitaPacienteImplCdU4Test {

    private static final DatosCancelacionCitaPaciente V1 =
            new DatosCancelacionCitaPaciente("CITA-SOL-001", "12345678Z", "No puedo acudir");
    private static final IllegalArgumentException FALLO_K5 = new IllegalArgumentException("fallo no previsto");

    private final VistaFalsa vista = new VistaFalsa();
    private final ClienteFalso cliente = new ClienteFalso();

    @Nested
    @DisplayName("CA y CC · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("Datos completos y confirmados, con cada respuesta del cliente")
        @CsvSource({"CA-PW-01, K1, EXITO", "CA-PW-02, K2, RECHAZO", "CA-PW-03, K3, SIN_CONEXION",
                "CA-PW-04, K4, SIN_CONEXION"})
        void confirmadaEachUse(String id, String respuesta, String esperado) {
            vista.datos = V1;
            vista.confirma = true;
            cliente.respuesta = respuesta;

            controlador().cancelarCita();

            assertEquals(List.of(V1.idCita()), vista.confirmacionesPedidas, id);
            assertEquals(1, cliente.llamadas, id);
            switch (esperado) {
                case "EXITO" -> {
                    assertEquals(List.of("Su cita CITA-SOL-001 ha quedado cancelada."), vista.exitos, id);
                    assertEquals(1, vista.limpiezas, id);
                }
                case "RECHAZO" -> {
                    assertEquals(List.of("La cita CITA-SOL-001 ya está cancelada."), vista.errores, id);
                    assertEquals(0, vista.limpiezas, id);
                }
                default -> {
                    assertEquals(List.of(ControladorCancelarCitaPacienteImpl.MENSAJE_SIN_CONEXION),
                            vista.errores, id);
                    assertEquals(0, vista.limpiezas, id);
                }
            }
        }

        @Test
        @DisplayName("CA-PW-05: un fallo no previsto del cliente se propaga")
        void falloNoPrevistoEachUse() {
            vista.datos = V1;
            vista.confirma = true;
            cliente.respuesta = "K5";

            assertSame(FALLO_K5, assertThrows(IllegalArgumentException.class, () -> controlador().cancelarCita()));
            assertEquals(List.of(), vista.exitos);
        }

        @Test
        @DisplayName("CA-PW-06: el paciente no confirma: no se envía nada")
        void noConfirmaEachUse() {
            vista.datos = V1;
            vista.confirma = false;
            cliente.respuesta = "K1";

            controlador().cancelarCita();

            assertEquals(0, cliente.llamadas);
            assertEquals(List.of(), vista.exitos);
            assertEquals(List.of(), vista.errores);
        }

        @Test
        @DisplayName("CA-PW-11: datos incompletos: aviso, sin pedir confirmación ni llamar al servidor")
        void datosIncompletosEachUse() {
            vista.datos = null;
            vista.confirma = true;
            cliente.respuesta = "K1";

            controlador().cancelarCita();

            assertEquals(List.of(ControladorCancelarCitaPacienteImpl.MENSAJE_DATOS_INCOMPLETOS), vista.errores);
            assertEquals(List.of(), vista.confirmacionesPedidas);
            assertEquals(0, cliente.llamadas);
        }

        @Test
        @DisplayName("CC-PW-01: la vista es obligatoria")
        void vistaNulaEachUse() {
            assertThrows(NullPointerException.class, () -> new ControladorCancelarCitaPacienteImpl(null, cliente));
        }

        @Test
        @DisplayName("CC-PW-02: el cliente es obligatorio")
        void clienteNuloEachUse() {
            assertThrows(NullPointerException.class, () -> new ControladorCancelarCitaPacienteImpl(vista, null));
        }
    }

    @Nested
    @DisplayName("CA y CC · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("No confirma, con cualquier respuesta: no se envía nada")
        @CsvSource({"CA-PW-07, K2", "CA-PW-08, K3", "CA-PW-09, K4", "CA-PW-10, K5"})
        void noConfirmaPairwise(String id, String respuesta) {
            vista.datos = V1;
            vista.confirma = false;
            cliente.respuesta = respuesta;

            controlador().cancelarCita();

            assertEquals(0, cliente.llamadas, id);
            assertEquals(List.of(), vista.errores, id);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("Datos incompletos, confirme o no, con cualquier respuesta")
        @CsvSource({"CA-PW-12, true, K2", "CA-PW-13, true, K3", "CA-PW-14, true, K4", "CA-PW-15, true, K5",
                "CA-PW-16, false, K1", "CA-PW-17, false, K2", "CA-PW-18, false, K3", "CA-PW-19, false, K4",
                "CA-PW-20, false, K5"})
        void datosIncompletosPairwise(String id, boolean confirma, String respuesta) {
            vista.datos = null;
            vista.confirma = confirma;
            cliente.respuesta = respuesta;

            controlador().cancelarCita();

            assertEquals(List.of(ControladorCancelarCitaPacienteImpl.MENSAJE_DATOS_INCOMPLETOS), vista.errores, id);
            assertEquals(0, cliente.llamadas, id);
        }

        @Test
        @DisplayName("CC-PW-03: vista y cliente null")
        void ambosNulosPairwise() {
            assertThrows(NullPointerException.class, () -> new ControladorCancelarCitaPacienteImpl(null, null));
        }
    }

    private ControladorCancelarCitaPacienteImpl controlador() {
        return new ControladorCancelarCitaPacienteImpl(vista, cliente);
    }

    private static final class VistaFalsa implements VistaCancelarCitaPaciente {

        DatosCancelacionCitaPaciente datos;
        boolean confirma;
        final List<String> confirmacionesPedidas = new ArrayList<>();
        final List<String> exitos = new ArrayList<>();
        final List<String> errores = new ArrayList<>();
        int limpiezas;

        @Override
        public DatosCancelacionCitaPaciente obtenerDatos() {
            return datos;
        }

        @Override
        public boolean confirmarCancelacion(String idCita) {
            confirmacionesPedidas.add(idCita);
            return confirma;
        }

        @Override
        public void mostrarExito(String mensaje) {
            exitos.add(mensaje);
        }

        @Override
        public void mostrarError(String mensaje) {
            errores.add(mensaje);
        }

        @Override
        public void limpiar() {
            limpiezas++;
        }
    }

    /** Responde según los códigos K1 a K5 del apartado 4.4 del diseño. */
    private static final class ClienteFalso implements ClienteCancelacionCitasPaciente {

        String respuesta;
        int llamadas;

        @Override
        public ResultadoCancelacion cancelarCita(DatosCancelacionCitaPaciente datos) {
            llamadas++;
            return switch (respuesta) {
                case "K1" -> new ResultadoCancelacion(true, "Su cita CITA-SOL-001 ha quedado cancelada.");
                case "K2" -> new ResultadoCancelacion(false, "La cita CITA-SOL-001 ya está cancelada.");
                case "K3" -> throw new ErrorComunicacionException("Sin conexión", null);
                case "K4" -> null;
                case "K5" -> throw FALLO_K5;
                default -> throw new IllegalArgumentException(respuesta);
            };
        }
    }
}
