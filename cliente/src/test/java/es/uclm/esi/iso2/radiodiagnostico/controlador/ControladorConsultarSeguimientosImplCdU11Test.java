package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.prueba.ClienteConsultaSeguimientos;
import es.uclm.esi.iso2.radiodiagnostico.prueba.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.prueba.PrioridadSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.ResultadoConsultaSeguimientos;
import es.uclm.esi.iso2.radiodiagnostico.prueba.SeguimientoPeriodico;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaConsultarSeguimientos;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas del controlador del cliente del CdU11 (unidades KC y KK de
 * {@code docs/testing/CdU11-diseno-pruebas.md}, apartado 7.5).
 */
@DisplayName("CdU11 · Controlador del cliente (diseño de pruebas)")
class ControladorConsultarSeguimientosImplCdU11Test {

    private static final SeguimientoPeriodico SEGUIMIENTO = new SeguimientoPeriodico("SEG-1",
            "12345678Z", "00000001R", "TAC", "Indicación ficticia", PrioridadSeguimiento.URGENTE,
            "Cada 2 semanas", LocalDate.of(2027, 1, 31), LocalDate.of(2027, 2, 28), 3, 0,
            LocalDate.of(2027, 1, 31), "EN_CURSO", List.of());
    private static final List<SeguimientoPeriodico> DOS = List.of(SEGUIMIENTO, SEGUIMIENTO);
    private static final String SIN_SEGUIMIENTOS =
            "El paciente 12345678Z no tiene pruebas de seguimiento periódicas.";
    private static final String RECHAZO = "El DNI del paciente es obligatorio.";

    /** Lo que había en la tabla antes de consultar, para ver si cambia. */
    private static final List<SeguimientoPeriodico> TABLA_ANTERIOR = List.of(SEGUIMIENTO);

    private final VistaFalsa vista = new VistaFalsa();
    @Nested
    @DisplayName("KC y KK · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0} · {1} {2} → {3}")
        @CsvSource({
            "KC-PW-01, V1, C1, TABLA",
            "KC-PW-02, V1, C2, VACIA_MSG",
            "KC-PW-03, V1, C3, VACIA_ERR",
            "KC-PW-04, V1, C4, SIN_CONEXION",
            "KC-PW-06, V2, C1, TABLA",
            "KC-PW-07, V2, C2, VACIA_MSG",
            "KC-PW-08, V2, C3, VACIA_ERR",
            "KC-PW-09, V2, C4, SIN_CONEXION",
            "KC-PW-11, V3, C1, DNI_VACIO", "KC-PW-12, V3, C2, DNI_VACIO", "KC-PW-13, V3, C3, DNI_VACIO",
            "KC-PW-14, V3, C4, DNI_VACIO", "KC-PW-15, V3, C5, DNI_VACIO",
            "KC-PW-16, V4, C1, DNI_VACIO", "KC-PW-17, V4, C2, DNI_VACIO", "KC-PW-18, V4, C3, DNI_VACIO",
            "KC-PW-19, V4, C4, DNI_VACIO", "KC-PW-20, V4, C5, DNI_VACIO",
            "KC-PW-21, V5, C1, DNI_VACIO", "KC-PW-22, V5, C2, DNI_VACIO", "KC-PW-23, V5, C3, DNI_VACIO",
            "KC-PW-24, V5, C4, DNI_VACIO", "KC-PW-25, V5, C5, DNI_VACIO"
        })
        @DisplayName("KC · pairwise del DNI de la vista y la respuesta del cliente")
        void pairwise(String id, String v, String c, String salida) {
            ClienteFalso cliente = new ClienteFalso(c);
            vista.dni = dni(v);

            new ControladorConsultarSeguimientosImpl(vista, cliente).consultarSeguimientos();

            comprobarSalida(salida, cliente);
        }

        @Test
        @DisplayName("KK-PW-01 a 04 · La vista y el cliente son obligatorios")
        void constructor() {
            ClienteFalso cliente = new ClienteFalso("C1");
            vista.dni = "12345678Z";
            new ControladorConsultarSeguimientosImpl(vista, cliente).consultarSeguimientos();
            assertEquals(DOS, vista.seguimientos);

            assertThrows(NullPointerException.class, () -> new ControladorConsultarSeguimientosImpl(null, cliente));
            assertThrows(NullPointerException.class, () -> new ControladorConsultarSeguimientosImpl(vista, null));
            assertThrows(NullPointerException.class, () -> new ControladorConsultarSeguimientosImpl(null, null));
        }
    }

    @Nested
    @DisplayName("KC y KK · Posibles fallos")
    class PosiblesFallos {

        @ParameterizedTest(name = "{0} ⚠ PF-4 · {1} C5")
        @CsvSource({"KC-PW-05, V1", "KC-PW-10, V2"})
        @DisplayName("KC ⚠ PF-4 · Una respuesta vacía del cliente se trata como sin conexión")
        void posibleFalloRespuestaNula(String id, String v) {
            ClienteFalso cliente = new ClienteFalso("C5");
            vista.dni = dni(v);

            new ControladorConsultarSeguimientosImpl(vista, cliente).consultarSeguimientos();

            comprobarSalida("SIN_CONEXION", cliente);
        }
    }

    /** Oráculo de las salidas del apartado 4.5. */
    private void comprobarSalida(String salida, ClienteFalso cliente) {
        switch (salida) {
            case "TABLA" -> {
                assertEquals("12345678Z", cliente.dniRecibido);
                assertEquals(DOS, vista.seguimientos);
                assertTrue(vista.mensajes.isEmpty());
                assertTrue(vista.errores.isEmpty());
            }
            case "VACIA_MSG" -> {
                assertEquals("12345678Z", cliente.dniRecibido);
                assertEquals(List.of(), vista.seguimientos);
                assertEquals(List.of(SIN_SEGUIMIENTOS), vista.mensajes);
                assertTrue(vista.errores.isEmpty());
            }
            case "VACIA_ERR" -> {
                assertEquals("12345678Z", cliente.dniRecibido);
                assertEquals(List.of(), vista.seguimientos);
                assertEquals(List.of(RECHAZO), vista.errores);
                assertTrue(vista.mensajes.isEmpty());
            }
            case "SIN_CONEXION" -> {
                assertEquals("12345678Z", cliente.dniRecibido);
                assertEquals(TABLA_ANTERIOR, vista.seguimientos);
                assertEquals(List.of(ControladorHistorialPruebasImpl.MENSAJE_SIN_CONEXION), vista.errores);
                assertTrue(vista.mensajes.isEmpty());
            }
            case "DNI_VACIO" -> {
                assertNull(cliente.dniRecibido, "no se llama al cliente");
                assertEquals(TABLA_ANTERIOR, vista.seguimientos);
                assertEquals(List.of(ControladorConsultarSeguimientosImpl.MENSAJE_DNI_VACIO), vista.errores);
                assertTrue(vista.mensajes.isEmpty());
            }
            default -> throw new IllegalArgumentException(salida);
        }
    }

    private static String dni(String v) {
        return switch (v) {
            case "V1" -> "12345678Z";
            case "V2" -> " 12345678Z ";
            case "V3" -> null;
            case "V4" -> "";
            case "V5" -> " ";
            default -> throw new IllegalArgumentException(v);
        };
    }

    /** Cliente falso que responde según el código C del apartado 4.5. */
    private static final class ClienteFalso implements ClienteConsultaSeguimientos {

        private final String respuesta;
        private String dniRecibido;

        ClienteFalso(String respuesta) {
            this.respuesta = respuesta;
        }

        @Override
        public ResultadoConsultaSeguimientos consultarSeguimientos(String dniPaciente) {
            dniRecibido = dniPaciente;
            return switch (respuesta) {
                case "C1" -> new ResultadoConsultaSeguimientos(true,
                        "Se han encontrado 2 pruebas de seguimiento periódicas.", DOS);
                case "C2" -> new ResultadoConsultaSeguimientos(true, SIN_SEGUIMIENTOS, List.of());
                case "C3" -> new ResultadoConsultaSeguimientos(false, RECHAZO, List.of());
                case "C4" -> throw new ErrorComunicacionException("Servidor parado", null);
                case "C5" -> null;
                default -> throw new IllegalArgumentException(respuesta);
            };
        }
    }

    private static final class VistaFalsa implements VistaConsultarSeguimientos {

        private String dni;
        private List<SeguimientoPeriodico> seguimientos = TABLA_ANTERIOR;
        private final List<String> mensajes = new ArrayList<>();
        private final List<String> errores = new ArrayList<>();

        @Override
        public String obtenerDniPaciente() {
            return dni;
        }

        @Override
        public void mostrarSeguimientos(List<SeguimientoPeriodico> seguimientos) {
            this.seguimientos = seguimientos;
        }

        @Override
        public void mostrarMensaje(String mensaje) {
            mensajes.add(mensaje);
        }

        @Override
        public void mostrarError(String mensaje) {
            errores.add(mensaje);
        }

        @Override
        public void limpiar() {
            dni = "";
            seguimientos = List.of();
        }
    }
}
