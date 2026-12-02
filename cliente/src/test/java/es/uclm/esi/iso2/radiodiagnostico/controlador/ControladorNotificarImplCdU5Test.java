package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

import es.uclm.esi.iso2.radiodiagnostico.notificacion.ClienteNotificaciones;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.DatosNotificacion;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.NotificacionEnviada;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.RespuestaListadoNotificaciones;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.ResultadoNotificacion;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaNotificar;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU5, unidades KN ({@code notificar}), KH ({@code verHistorial}) y KK (constructor) de
 * {@link ControladorNotificarImpl}. La vista y el cliente HTTP son dobles.
 * Diseño: docs/testing/CdU5-diseno-pruebas.md.
 */
@DisplayName("CdU5 · ControladorNotificarImpl")
class ControladorNotificarImplCdU5Test {

    private static final DatosNotificacion DATOS = new DatosNotificacion("12345678Z", "SMS", "Asunto", "Mensaje");
    private static final List<NotificacionEnviada> DOS = List.of(
            new NotificacionEnviada("NOT-002", "12345678Z", "GENERAL", "SMS", "600111222", "B", "b",
                    LocalDateTime.of(2026, 12, 2, 10, 0)),
            new NotificacionEnviada("NOT-001", "12345678Z", "GENERAL", "APLICACION", "12345678Z", "A", "a",
                    LocalDateTime.of(2026, 12, 1, 10, 0)));

    @Nested
    @DisplayName("KN · Pairwise (= producto cartesiano): notificar")
    class Notificar {

        @ParameterizedTest(name = "{0}")
        @DisplayName("KN-PW-01 a KN-PW-08")
        @CsvSource(delimiter = '|', value = {
                "KN-PW-01 = KN-DC-02 | V1 C1 | EXITO",
                "KN-PW-02 = KN-DC-03 | V1 C2 | ERROR(servidor)",
                "KN-PW-03 | V1 C3 | ERROR(conexión)",
                "KN-PW-04 (PF-5) | V1 C4 | ERROR(conexión)",
                "KN-PW-05 = KN-DC-01 | V2 C1 | ERROR(canal)",
                "KN-PW-06 | V2 C2 | ERROR(canal)",
                "KN-PW-07 | V2 C3 | ERROR(canal)",
                "KN-PW-08 | V2 C4 | ERROR(canal)"})
        void notificar(String id, String entradas, String esperado) {
            String[] e = entradas.split(" ");
            VistaFalsa vista = new VistaFalsa();
            vista.datos = e[0].equals("V1") ? DATOS : null;
            vista.dni = "12345678Z";
            ClienteFalso cliente = new ClienteFalso(e[1], "C1");

            new ControladorNotificarImpl(vista, cliente).notificar();

            switch (esperado) {
                case "EXITO" -> {
                    assertEquals(List.of("exito:Notificación NOT-001 enviada por SMS al 600111222.", "limpiar",
                            "historial:2 notificación(es) encontradas."), vista.acciones, id);
                    assertEquals(DOS, vista.historial, id);
                }
                case "ERROR(servidor)" -> assertEquals(List.of("error:El campo asunto es obligatorio."), vista.acciones, id);
                case "ERROR(conexión)" -> assertEquals(List.of("error:" + ControladorNotificarImpl.MENSAJE_SIN_CONEXION),
                        vista.acciones, id);
                case "ERROR(canal)" -> {
                    assertEquals(List.of("error:" + ControladorNotificarImpl.MENSAJE_SIN_CANAL), vista.acciones, id);
                    assertEquals(0, cliente.notificaciones, id + ": no se llama al servidor");
                }
                default -> fail(esperado);
            }
            if (e[0].equals("V1")) {
                assertEquals(1, cliente.notificaciones, id);
                assertEquals(DATOS, cliente.datosRecibidos, id);
            }
        }
    }

    @Nested
    @DisplayName("KH · Pairwise (= producto cartesiano): ver historial")
    class Historial {

        @ParameterizedTest(name = "{0}")
        @DisplayName("KH-PW-01 a KH-PW-25")
        @CsvSource(delimiter = '|', value = {
                "KH-PW-01 = KH-DC-02 = KH-MC-03 | D1 C1 | LISTA",
                "KH-PW-02 = KH-DC-03 | D1 C2 | ERROR(servidor)",
                "KH-PW-03 | D1 C3 | ERROR(conexión)",
                "KH-PW-04 (PF-5) | D1 C4 | ERROR(conexión)",
                "KH-PW-05 (PF-5) | D1 C5 | ERROR(conexión)",
                "KH-PW-06 = KH-DC-01 | D2 C1 | ERROR(dni)",
                "KH-PW-07 | D2 C2 | ERROR(dni)",
                "KH-PW-08 | D2 C3 | ERROR(dni)",
                "KH-PW-09 | D2 C4 | ERROR(dni)",
                "KH-PW-10 | D2 C5 | ERROR(dni)",
                "KH-PW-11 = KH-MC-02 | D3 C1 | ERROR(dni)",
                "KH-PW-12 | D3 C2 | ERROR(dni)",
                "KH-PW-13 | D3 C3 | ERROR(dni)",
                "KH-PW-14 | D3 C4 | ERROR(dni)",
                "KH-PW-15 | D3 C5 | ERROR(dni)",
                "KH-PW-16 = KH-MC-01 | D4 C1 | ERROR(dni)",
                "KH-PW-17 | D4 C2 | ERROR(dni)",
                "KH-PW-18 | D4 C3 | ERROR(dni)",
                "KH-PW-19 | D4 C4 | ERROR(dni)",
                "KH-PW-20 | D4 C5 | ERROR(dni)",
                "KH-PW-21 | D5 C1 | LISTA",
                "KH-PW-22 | D5 C2 | ERROR(servidor)",
                "KH-PW-23 | D5 C3 | ERROR(conexión)",
                "KH-PW-24 (PF-5) | D5 C4 | ERROR(conexión)",
                "KH-PW-25 (PF-5) | D5 C5 | ERROR(conexión)"})
        void historial(String id, String entradas, String esperado) {
            String[] e = entradas.split(" ");
            VistaFalsa vista = new VistaFalsa();
            vista.dni = switch (e[0]) {
                case "D1" -> "12345678Z";
                case "D2" -> "";
                case "D3" -> " ";
                case "D4" -> null;
                case "D5" -> " 12345678Z ";
                default -> throw new IllegalArgumentException(e[0]);
            };
            ClienteFalso cliente = new ClienteFalso("C1", e[1]);

            new ControladorNotificarImpl(vista, cliente).verHistorial();

            switch (esperado) {
                case "LISTA" -> {
                    assertEquals(List.of("historial:2 notificación(es) encontradas."), vista.acciones, id);
                    assertEquals(DOS, vista.historial, id);
                }
                case "ERROR(servidor)" -> {
                    assertEquals(List.of("historial:", "error:El campo dni es obligatorio."), vista.acciones, id);
                    assertEquals(List.of(), vista.historial, id + ": se vacía la tabla");
                }
                case "ERROR(conexión)" -> assertEquals(List.of("error:" + ControladorNotificarImpl.MENSAJE_SIN_CONEXION),
                        vista.acciones, id);
                case "ERROR(dni)" -> {
                    assertEquals(List.of("error:" + ControladorNotificarImpl.MENSAJE_SIN_DNI), vista.acciones, id);
                    assertEquals(0, cliente.historiales, id + ": no se llama al servidor");
                }
                default -> fail(esperado);
            }
            if (!esperado.equals("ERROR(dni)")) {
                assertEquals("12345678Z", cliente.dniRecibido, id + ": se envía el DNI recortado");
            }
        }
    }

    @Nested
    @DisplayName("KK · Pairwise (= producto cartesiano): constructor")
    class Constructor {

        @ParameterizedTest(name = "{0}")
        @DisplayName("KK-PW-01 a KK-PW-04")
        @CsvSource(delimiter = '|', value = {"KK-PW-01 | V V | OK", "KK-PW-02 | V N | NPE", "KK-PW-03 | N V | NPE",
                "KK-PW-04 | N N | NPE"})
        void constructor(String id, String entradas, String esperado) {
            String[] e = entradas.split(" ");
            VistaFalsa vista = e[0].equals("V") ? new VistaFalsa() : null;
            ClienteFalso cliente = e[1].equals("V") ? new ClienteFalso("C1", "C1") : null;
            if (esperado.equals("OK")) {
                new ControladorNotificarImpl(vista, cliente).notificar();
                assertEquals(List.of("error:" + ControladorNotificarImpl.MENSAJE_SIN_CANAL), vista.acciones, id);
            } else {
                assertThrows(NullPointerException.class, () -> new ControladorNotificarImpl(vista, cliente), id);
            }
        }
    }

    private static final class VistaFalsa implements VistaNotificar {
        DatosNotificacion datos;
        String dni;
        List<NotificacionEnviada> historial;
        final List<String> acciones = new ArrayList<>();

        @Override
        public DatosNotificacion obtenerDatos() {
            return datos;
        }

        @Override
        public String obtenerDniPaciente() {
            return dni;
        }

        @Override
        public void mostrarHistorial(List<NotificacionEnviada> notificaciones, String mensaje) {
            historial = notificaciones;
            acciones.add("historial:" + mensaje);
        }

        @Override
        public void mostrarExito(String mensaje) {
            acciones.add("exito:" + mensaje);
        }

        @Override
        public void mostrarError(String mensaje) {
            acciones.add("error:" + mensaje);
        }

        @Override
        public void limpiarMensaje() {
            acciones.add("limpiar");
        }
    }

    /** Respuestas: C1 correcta; C2 rechazada; C3 sin conexión; C4 null; C5 correcta sin la lista (solo historial). */
    private static final class ClienteFalso implements ClienteNotificaciones {
        private final String alNotificar;
        private final String alPedirHistorial;
        int notificaciones;
        int historiales;
        DatosNotificacion datosRecibidos;
        String dniRecibido;

        ClienteFalso(String alNotificar, String alPedirHistorial) {
            this.alNotificar = alNotificar;
            this.alPedirHistorial = alPedirHistorial;
        }

        @Override
        public ResultadoNotificacion notificar(DatosNotificacion datos) {
            notificaciones++;
            datosRecibidos = datos;
            return switch (alNotificar) {
                case "C1" -> new ResultadoNotificacion(true, "Notificación NOT-001 enviada por SMS al 600111222.", "NOT-001");
                case "C2" -> new ResultadoNotificacion(false, "El campo asunto es obligatorio.", null);
                case "C3" -> throw sinConexion();
                default -> null;
            };
        }

        @Override
        public RespuestaListadoNotificaciones historialPaciente(String dniPaciente) {
            historiales++;
            dniRecibido = dniPaciente;
            return switch (alPedirHistorial) {
                case "C1" -> new RespuestaListadoNotificaciones(true, "2 notificación(es) encontradas.", DOS);
                case "C2" -> new RespuestaListadoNotificaciones(false, "El campo dni es obligatorio.", List.of());
                case "C3" -> throw sinConexion();
                case "C5" -> new RespuestaListadoNotificaciones(true, "2 notificación(es) encontradas.", null);
                default -> null;
            };
        }

        private static ErrorComunicacionException sinConexion() {
            return new ErrorComunicacionException("Servidor no disponible", new IOException("Conexión rechazada"));
        }
    }
}
