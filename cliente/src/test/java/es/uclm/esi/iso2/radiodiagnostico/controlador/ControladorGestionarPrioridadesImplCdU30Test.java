package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.ClienteGestionPrioridades;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.DatosCambioPrioridad;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ResultadoCambioPrioridad;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ResultadoConsultaPrioridades;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudPrueba;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaGestionarPrioridades;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU30, unidades CQ, CP y CC. Diseño: docs/testing/CdU30-diseno-pruebas.md (apartados 4.6 a 4.8).
 * La vista y el cliente son dobles hechos a mano. Datos ficticios (RGPD).
 */
@DisplayName("CdU30 · ControladorGestionarPrioridadesImpl")
class ControladorGestionarPrioridadesImplCdU30Test {

    private static final List<SolicitudPrueba> DOS = List.of(
            new SolicitudPrueba("SOL-001", "FICTICIO-001", "00000001R", "Radiografía", "URGENTE", "PENDIENTE",
                    LocalDateTime.of(2026, 12, 1, 9, 0)),
            new SolicitudPrueba("SOL-002", "FICTICIO-002", "00000001R", "TAC", "URGENTE", "PENDIENTE", null));
    private static final String EXITO = "Prioridad de la solicitud SOL-001 cambiada a URGENTE.";
    private static final String RECHAZO = "La solicitud SOL-001 ya tiene la prioridad URGENTE.";
    private static final String RECHAZO_CONSULTA = "La petición de prioridad no tiene un formato válido.";
    private static final DatosCambioPrioridad[] DATOS = {
            new DatosCambioPrioridad("SOL-001", "URGENTE", "Empeoramiento clínico"), null,
            new DatosCambioPrioridad("SOL-001", "URGENTE", "a".repeat(200)),
            new DatosCambioPrioridad("SOL-001", "URGENTE", "a".repeat(201)),
            new DatosCambioPrioridad("SOL-001", "URGENTE", "a".repeat(199))};

    @Nested
    @DisplayName("CQ, CP y CC · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CP-EU-01 a CP-EU-11")
        @CsvSource(delimiter = '|', value = {
                "CP-EU-01 = CP-PW-01 = CP-DC-05 | D1 C1 R1 | EXITO+TABLA",
                "CP-EU-02 | D3 C1 R1 | EXITO+TABLA",
                "CP-EU-03 = CP-PW-21 | D5 C1 R1 | EXITO+TABLA",
                "CP-EU-04 | D1 C1 R2 | EXITO+SIN_CONEXION",
                "CP-EU-05 | D1 C1 R3 | EXITO+SIN_CONEXION",
                "CP-EU-06 = CP-DC-04 | D1 C2 R1 | ERROR(servidor)",
                "CP-EU-07 | D1 C3 R1 | SIN_CONEXION",
                "CP-EU-08 = CP-PW-04 = CP-DC-03 | D1 C4 R1 | SIN_CONEXION",
                "CP-EU-09 = CP-PW-05 | D1 C5 R1 | IAE",
                "CP-EU-10 = CP-DC-01 | D2 C1 R1 | INCOMPLETOS",
                "CP-EU-11 = CP-PW-16 = CP-DC-02 | D4 C1 R1 | MOTIVO_LARGO"})
        void cambiarEachUse(String id, String entradas, String esperado) {
            comprobarCambio(id, entradas, esperado);
        }
    }

    @Nested
    @DisplayName("CQ, CP y CC · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CQ-PW-01 a CQ-PW-12 (each use: 01 a 07)")
        @CsvSource(delimiter = '|', value = {
                "CQ-PW-01 = CQ-DC-02 | F1 C1 | TABLA(2)",
                "CQ-PW-02 = CQ-DC-03 | F1 C2 | VACIA+MENSAJE",
                "CQ-PW-03 = CQ-DC-04 | F1 C3 | VACIA+ERROR(servidor)",
                "CQ-PW-04 | F1 C4 | SIN_CONEXION",
                "CQ-PW-05 = CQ-DC-01 | F1 C5 | SIN_CONEXION",
                "CQ-PW-06 | F1 C6 | IAE",
                "CQ-PW-07 | F2 C1 | TABLA(2)",
                "CQ-PW-08 | F2 C2 | VACIA+MENSAJE",
                "CQ-PW-09 | F2 C3 | VACIA+ERROR(servidor)",
                "CQ-PW-10 | F2 C4 | SIN_CONEXION",
                "CQ-PW-11 | F2 C5 | SIN_CONEXION",
                "CQ-PW-12 | F2 C6 | IAE"})
        void consultarPairwise(String id, String entradas, String esperado) {
            String[] codigos = entradas.trim().split(" ");
            VistaFalsa vista = new VistaFalsa();
            vista.filtro = codigos[0].equals("F1") ? null : "URGENTE";
            ClienteFalso cliente = new ClienteFalso(codigos[1], "C1");
            ControladorGestionarPrioridades controlador = new ControladorGestionarPrioridadesImpl(vista, cliente);

            if (esperado.trim().equals("IAE")) {
                assertThrows(IllegalArgumentException.class, controlador::consultarPendientes, id);
                return;
            }
            controlador.consultarPendientes();

            switch (esperado.trim()) {
                case "TABLA(2)" -> {
                    assertEquals(DOS, vista.solicitudes, id);
                    assertEquals(List.of(), vista.mensajes, id);
                    assertEquals(List.of(), vista.errores, id);
                }
                case "VACIA+MENSAJE" -> {
                    assertEquals(List.of(), vista.solicitudes, id);
                    assertEquals(List.of("No hay solicitudes pendientes."), vista.mensajes, id);
                    assertEquals(List.of(), vista.errores, id);
                }
                case "VACIA+ERROR(servidor)" -> {
                    assertEquals(List.of(), vista.solicitudes, id);
                    assertEquals(List.of(RECHAZO_CONSULTA), vista.errores, id);
                }
                default -> {
                    assertNull(vista.solicitudes, id + ": la tabla no cambia");
                    assertEquals(List.of(ControladorGestionarPrioridadesImpl.MENSAJE_SIN_CONEXION), vista.errores, id);
                }
            }
            assertEquals(java.util.Arrays.asList(vista.filtro), cliente.filtros, id + ": el cliente recibe el filtro");
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CP-PW-01 a CP-PW-25")
        @CsvFileSource(resources = "/cdu30/cp-pairwise.csv", delimiter = '|')
        void cambiarPairwise(String id, String entradas, String esperado) {
            comprobarCambio(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CC-PW-01 a CC-PW-04 (each use: 01 a 03)")
        @CsvSource(delimiter = '|', value = {"CC-PW-01 | V V", "CC-PW-02 | V N", "CC-PW-03 | N V", "CC-PW-04 | N N"})
        void constructorPairwise(String id, String entradas) {
            String[] codigos = entradas.trim().split(" ");
            VistaFalsa vista = codigos[0].equals("V") ? new VistaFalsa() : null;
            ClienteFalso cliente = codigos[1].equals("V") ? new ClienteFalso("C1", "C1") : null;

            if (vista != null && cliente != null) {
                vista.filtro = "URGENTE";
                new ControladorGestionarPrioridadesImpl(vista, cliente).consultarPendientes();
                assertEquals(DOS, vista.solicitudes, id);
            } else {
                assertThrows(NullPointerException.class, () -> new ControladorGestionarPrioridadesImpl(vista, cliente),
                        id);
            }
        }
    }

    /**
     * D: datos de la vista; C: respuesta al cambio; R: respuesta al refresco (apartado 4.7).
     * Precondición: antes se ha consultado con el filtro URGENTE.
     */
    private static void comprobarCambio(String id, String entradas, String esperado) {
        String[] codigos = entradas.trim().split(" ");
        VistaFalsa vista = new VistaFalsa();
        String refresco = switch (codigos[2]) {
            case "R1" -> "C1";
            case "R2" -> "C4";
            default -> "C5";
        };
        ClienteFalso cliente = new ClienteFalso("C1", refresco);
        ControladorGestionarPrioridades controlador = new ControladorGestionarPrioridadesImpl(vista, cliente);
        vista.filtro = "URGENTE";
        controlador.consultarPendientes();
        vista.reiniciar();
        cliente.filtros.clear();
        cliente.respuestaCambio = codigos[1];
        vista.datos = DATOS[Integer.parseInt(codigos[0].substring(1)) - 1];
        vista.filtro = "ORDINARIO"; // El refresco debe usar el último filtro consultado, no el que haya ahora.

        if (esperado.trim().equals("IAE")) {
            assertThrows(IllegalArgumentException.class, controlador::cambiarPrioridad, id);
            return;
        }
        controlador.cambiarPrioridad();

        switch (esperado.trim()) {
            case "INCOMPLETOS", "MOTIVO_LARGO" -> {
                assertEquals(List.of(esperado.trim().equals("INCOMPLETOS")
                        ? ControladorGestionarPrioridadesImpl.MENSAJE_DATOS_INCOMPLETOS
                        : ControladorGestionarPrioridadesImpl.MENSAJE_MOTIVO_LARGO), vista.errores, id);
                assertEquals(List.of(), cliente.cambios, id + ": no debe llamar al cliente");
                return;
            }
            case "EXITO+TABLA" -> {
                assertEquals(List.of(EXITO), vista.exitos, id);
                assertEquals(DOS, vista.solicitudes, id);
                assertEquals(List.of(), vista.errores, id);
                assertEquals(List.of("URGENTE"), cliente.filtros, id + ": se refresca con el último filtro");
            }
            case "EXITO+SIN_CONEXION" -> {
                assertEquals(List.of(EXITO), vista.exitos, id);
                assertEquals(List.of(ControladorGestionarPrioridadesImpl.MENSAJE_SIN_CONEXION), vista.errores, id);
            }
            case "ERROR(servidor)" -> {
                assertEquals(List.of(), vista.exitos, id);
                assertEquals(List.of(RECHAZO), vista.errores, id);
                assertEquals(List.of(), cliente.filtros, id + ": no se refresca");
            }
            case "SIN_CONEXION" -> {
                assertEquals(List.of(), vista.exitos, id);
                assertEquals(List.of(ControladorGestionarPrioridadesImpl.MENSAJE_SIN_CONEXION), vista.errores, id);
            }
            default -> throw new AssertionError(id + ": resultado esperado desconocido: " + esperado);
        }
        assertEquals(List.of(vista.datos), cliente.cambios, id + ": el cliente recibe los datos una vez");
    }

    private static final class VistaFalsa implements VistaGestionarPrioridades {
        String filtro;
        DatosCambioPrioridad datos;
        List<SolicitudPrueba> solicitudes;
        List<String> mensajes = new ArrayList<>();
        List<String> exitos = new ArrayList<>();
        List<String> errores = new ArrayList<>();

        void reiniciar() {
            solicitudes = null;
            mensajes = new ArrayList<>();
            exitos = new ArrayList<>();
            errores = new ArrayList<>();
        }

        @Override
        public String obtenerFiltro() {
            return filtro;
        }

        @Override
        public void mostrarSolicitudes(List<SolicitudPrueba> lista) {
            solicitudes = lista;
        }

        @Override
        public DatosCambioPrioridad obtenerDatosCambio() {
            return datos;
        }

        @Override
        public void mostrarMensaje(String mensaje) {
            mensajes.add(mensaje);
        }

        @Override
        public void mostrarExito(String mensaje) {
            exitos.add(mensaje);
        }

        @Override
        public void mostrarError(String mensaje) {
            errores.add(mensaje);
        }
    }

    /**
     * Consulta (C de CQ): C1 dos, C2 ninguna, C3 rechazo, C4 sin conexión, C5 null, C6 IAE.
     * Cambio (C de CP): C1 correcto, C2 rechazo, C3 sin conexión, C4 null, C5 IAE.
     */
    private static final class ClienteFalso implements ClienteGestionPrioridades {
        private final String respuestaConsulta;
        private final String respuestaRefresco;
        String respuestaCambio = "C1";
        final List<String> filtros = new ArrayList<>();
        final List<DatosCambioPrioridad> cambios = new ArrayList<>();

        ClienteFalso(String respuestaConsulta, String respuestaRefresco) {
            this.respuestaConsulta = respuestaConsulta;
            this.respuestaRefresco = respuestaRefresco;
        }

        @Override
        public ResultadoConsultaPrioridades consultarPendientes(String prioridad) {
            filtros.add(prioridad);
            String respuesta = cambios.isEmpty() ? respuestaConsulta : respuestaRefresco;
            return switch (respuesta) {
                case "C1" -> new ResultadoConsultaPrioridades(true, "Se han encontrado 2 solicitudes pendientes.", DOS);
                case "C2" -> new ResultadoConsultaPrioridades(true, "No hay solicitudes pendientes.", List.of());
                case "C3" -> new ResultadoConsultaPrioridades(false, RECHAZO_CONSULTA, List.of());
                case "C4" -> throw new ErrorComunicacionException("Servidor no disponible", null);
                case "C5" -> null;
                default -> throw new IllegalArgumentException("fallo no previsto");
            };
        }

        @Override
        public ResultadoCambioPrioridad cambiarPrioridad(DatosCambioPrioridad datos) {
            cambios.add(datos);
            return switch (respuestaCambio) {
                case "C1" -> new ResultadoCambioPrioridad(true, EXITO);
                case "C2" -> new ResultadoCambioPrioridad(false, RECHAZO);
                case "C3" -> throw new ErrorComunicacionException("Servidor no disponible", null);
                case "C4" -> null;
                default -> throw new IllegalArgumentException("fallo no previsto");
            };
        }
    }
}
