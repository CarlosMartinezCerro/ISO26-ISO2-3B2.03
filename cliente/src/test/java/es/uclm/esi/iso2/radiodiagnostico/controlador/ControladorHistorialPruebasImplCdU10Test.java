package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.informe.ClienteHistorialPruebas;
import es.uclm.esi.iso2.radiodiagnostico.informe.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.informe.PruebaHistorica;
import es.uclm.esi.iso2.radiodiagnostico.informe.ResultadoHistorialPruebas;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaHistorialPruebas;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas del controlador del cliente del CdU10 (unidades KC y KK de
 * {@code docs/testing/CdU10-diseno-pruebas.md}, apartado 7.3).
 */
@DisplayName("CdU10 · Controlador del cliente (diseño de pruebas)")
class ControladorHistorialPruebasImplCdU10Test {

    private static final PruebaHistorica REALIZADA = new PruebaHistorica("IMG-001", "12345678Z", "TAC",
            "REALIZADA", "INF-10", "PACS-1", LocalDateTime.of(2026, 5, 10, 10, 0));
    private static final PruebaHistorica SOLICITADA = new PruebaHistorica("SOL-001", "12345678Z",
            "Resonancia magnética", "PENDIENTE", "-", "-", null);
    private static final List<PruebaHistorica> DOS = List.of(REALIZADA, SOLICITADA);
    private static final String SIN_PRUEBAS = "El paciente 12345678Z no tiene pruebas históricas registradas.";
    private static final String RECHAZO = "El DNI del paciente es obligatorio.";

    /** Lo que había en la tabla antes de consultar, para ver si cambia. */
    private static final List<PruebaHistorica> TABLA_ANTERIOR = List.of(REALIZADA);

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

            new ControladorHistorialPruebasImpl(vista, cliente).consultarPruebasHistoricas();

            comprobarSalida(salida, cliente);
        }

        @Test
        @DisplayName("KK-PW-01 a 04 · La vista y el cliente son obligatorios")
        void constructor() {
            ClienteFalso cliente = new ClienteFalso("C1");
            vista.dni = "12345678Z";
            new ControladorHistorialPruebasImpl(vista, cliente).consultarPruebasHistoricas();
            assertEquals(DOS, vista.pruebas);

            assertThrows(NullPointerException.class, () -> new ControladorHistorialPruebasImpl(null, cliente));
            assertThrows(NullPointerException.class, () -> new ControladorHistorialPruebasImpl(vista, null));
            assertThrows(NullPointerException.class, () -> new ControladorHistorialPruebasImpl(null, null));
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

            new ControladorHistorialPruebasImpl(vista, cliente).consultarPruebasHistoricas();

            comprobarSalida("SIN_CONEXION", cliente);
        }
    }

    /** Oráculo de las salidas del apartado 4.4. */
    private void comprobarSalida(String salida, ClienteFalso cliente) {
        switch (salida) {
            case "TABLA" -> {
                assertEquals("12345678Z", cliente.dniRecibido);
                assertEquals(DOS, vista.pruebas);
                assertTrue(vista.mensajes.isEmpty());
                assertTrue(vista.errores.isEmpty());
            }
            case "VACIA_MSG" -> {
                assertEquals("12345678Z", cliente.dniRecibido);
                assertEquals(List.of(), vista.pruebas);
                assertEquals(List.of(SIN_PRUEBAS), vista.mensajes);
                assertTrue(vista.errores.isEmpty());
            }
            case "VACIA_ERR" -> {
                assertEquals("12345678Z", cliente.dniRecibido);
                assertEquals(List.of(), vista.pruebas);
                assertEquals(List.of(RECHAZO), vista.errores);
                assertTrue(vista.mensajes.isEmpty());
            }
            case "SIN_CONEXION" -> {
                assertEquals("12345678Z", cliente.dniRecibido);
                assertEquals(TABLA_ANTERIOR, vista.pruebas);
                assertEquals(List.of(ControladorHistorialPruebasImpl.MENSAJE_SIN_CONEXION), vista.errores);
                assertTrue(vista.mensajes.isEmpty());
            }
            case "DNI_VACIO" -> {
                assertNull(cliente.dniRecibido, "no se llama al cliente");
                assertEquals(TABLA_ANTERIOR, vista.pruebas);
                assertEquals(List.of(ControladorHistorialPruebasImpl.MENSAJE_DNI_VACIO), vista.errores);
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

    /** Cliente falso que responde según el código C del apartado 4.4. */
    private static final class ClienteFalso implements ClienteHistorialPruebas {

        private final String respuesta;
        private String dniRecibido;

        ClienteFalso(String respuesta) {
            this.respuesta = respuesta;
        }

        @Override
        public ResultadoHistorialPruebas consultarPruebasHistoricas(String dniPaciente) {
            dniRecibido = dniPaciente;
            return switch (respuesta) {
                case "C1" -> new ResultadoHistorialPruebas(true, "Se han encontrado 2 pruebas históricas.", DOS);
                case "C2" -> new ResultadoHistorialPruebas(true, SIN_PRUEBAS, List.of());
                case "C3" -> new ResultadoHistorialPruebas(false, RECHAZO, List.of());
                case "C4" -> throw new ErrorComunicacionException("Servidor parado", null);
                case "C5" -> null;
                default -> throw new IllegalArgumentException(respuesta);
            };
        }
    }

    private static final class VistaFalsa implements VistaHistorialPruebas {

        private String dni;
        private List<PruebaHistorica> pruebas = TABLA_ANTERIOR;
        private final List<String> mensajes = new ArrayList<>();
        private final List<String> errores = new ArrayList<>();

        @Override
        public String obtenerDniPaciente() {
            return dni;
        }

        @Override
        public void mostrarPruebas(List<PruebaHistorica> pruebas) {
            this.pruebas = pruebas;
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
            pruebas = List.of();
        }
    }
}
