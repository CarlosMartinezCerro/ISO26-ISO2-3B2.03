package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteReprogramacionCitas;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosReprogramacionCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoReprogramacion;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoNotificacionReprogramacion;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.CanalNotificacion;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaReprogramarCita;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU26, unidades CA, CQ y CC. Diseño: docs/testing/CdU26-diseno-pruebas.md.
 * Solo están los casos que no cubre {@link ControladorReprogramarCitaImplTest}.
 * La vista y el cliente son dobles hechos a mano.
 */
@DisplayName("CdU26 · ControladorReprogramarCitaImpl")
class ControladorReprogramarCitaImplCdU26Test {

    private static final DatosReprogramacionCita DATOS = new DatosReprogramacionCita("CITA-SOL-001",
            LocalDateTime.of(2026, 11, 20, 12, 0), "Avería del equipo", CanalNotificacion.SMS);
    private static final String EXITO = "Cita CITA-SOL-001 reprogramada para el 20/11/2026 12:00 en SALA-RX-1."
            + " El paciente debe confirmar la nueva fecha.";
    private static final String RECHAZO = "La sala SALA-RX-1 ya está ocupada el 20/11/2026 12:00.";
    private static final List<CitaPaciente> CITAS = List.of(
            new CitaPaciente("CITA-SOL-001", "SOL-001", "FICTICIO-001", "Radiografía",
                    LocalDateTime.of(2026, 11, 18, 9, 30), "SALA-RX-1", "ASIGNADA"),
            new CitaPaciente("CITA-SOL-002", "SOL-002", "FICTICIO-001", "TAC",
                    LocalDateTime.of(2026, 11, 19, 11, 0), "SALA-RX-2", "CONFIRMADA"));

    @Nested
    @DisplayName("CA, CQ y CC · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CA-EU-02 y CA-EU-06")
        @CsvSource(delimiter = '|', value = {
                "CA-EU-02 | V1 C1 R2 | EXITO+SIN_CONEXION",
                "CA-EU-06 = CA-PW-09 | V1 C7 R1 | IAE"})
        void reprogramarEachUse(String id, String entradas, String esperado) {
            comprobarReprogramacion(id, entradas, esperado);
        }

        @Test
        @DisplayName("CA-EU-05 = CA-PW-07 · Posible fallo PX-3: el cliente devuelve null")
        void posibleFalloPx3EachUse() {
            comprobarReprogramacion("CA-EU-05", "V1 C4 R1", "SIN_CONEXION");
        }
    }

    @Nested
    @DisplayName("CA, CQ y CC · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CA-PW-01 a CA-PW-10")
        @CsvSource(delimiter = '|', value = {
                "CA-PW-02 | V2 C1 R2 | INCOMPLETOS",
                "CA-PW-03 | V1 C2 R2 | ERROR",
                "CA-PW-04 | V2 C2 R1 | INCOMPLETOS",
                "CA-PW-06 | V2 C3 R2 | INCOMPLETOS",
                "CA-PW-08 | V2 C4 R2 | INCOMPLETOS",
                "CA-PW-10 | V2 C5 R2 | INCOMPLETOS"})
        void reprogramarPairwise(String id, String entradas, String esperado) {
            comprobarReprogramacion(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CQ-PW-01 a CQ-PW-16")
        @CsvSource(delimiter = '|', value = {
                "CQ-PW-06 | Q2 L2 | BUSQUEDA_VACIA",
                "CQ-PW-07 | Q2 L3 | BUSQUEDA_VACIA",
                "CQ-PW-08 | Q2 L4 | BUSQUEDA_VACIA",
                "CQ-PW-09 | Q3 L1 | BUSQUEDA_VACIA",
                "CQ-PW-10 | Q3 L2 | BUSQUEDA_VACIA",
                "CQ-PW-11 | Q3 L3 | BUSQUEDA_VACIA",
                "CQ-PW-12 | Q3 L4 | BUSQUEDA_VACIA",
                "CQ-PW-14 | Q4 L2 | BUSQUEDA_VACIA",
                "CQ-PW-15 | Q4 L3 | BUSQUEDA_VACIA",
                "CQ-PW-16 | Q4 L4 | BUSQUEDA_VACIA"})
        void buscarPairwise(String id, String entradas, String esperado) {
            comprobarBusqueda(id, entradas, esperado);
        }

        @Test
        @DisplayName("CQ-PW-04 · Posible fallo PX-3: el cliente devuelve null al buscar")
        void posibleFalloPx3Pairwise() {
            comprobarBusqueda("CQ-PW-04", "Q1 L4", "SIN_CONEXION");
        }

        @Test
        @DisplayName("CC-PW-02: el cliente es obligatorio")
        void clienteNulo() {
            assertThrows(NullPointerException.class, () -> new ControladorReprogramarCitaImpl(new VistaFalsa(), null));
        }

        @Test
        @DisplayName("CC-PW-03: la vista es obligatoria")
        void vistaNula() {
            assertThrows(NullPointerException.class, () -> new ControladorReprogramarCitaImpl(null, new ClienteFalso()));
        }

        @Test
        @DisplayName("CC-PW-04: ambos son obligatorios")
        void ambosNulos() {
            assertThrows(NullPointerException.class, () -> new ControladorReprogramarCitaImpl(null, null));
        }

        @Test
        @DisplayName("CdU6-CC-01: el canal ausente no llega al cliente HTTP")
        void canalAusente() {
            VistaFalsa vista = new VistaFalsa();
            vista.datos = new DatosReprogramacionCita("CITA-SOL-001", DATOS.nuevaFechaHora(), "Avería");
            ClienteFalso cliente = new ClienteFalso();

            new ControladorReprogramarCitaImpl(vista, cliente).reprogramarCita();

            assertEquals(List.of(ControladorReprogramarCitaImpl.MENSAJE_DATOS_INCOMPLETOS), vista.errores);
            assertEquals(0, cliente.reprogramaciones.size());
        }

        @Test
        @DisplayName("CdU6-CC-02: una cita reprogramada con aviso no enviado se muestra como aviso")
        void resultadoParcialNoEnviado() {
            VistaFalsa vista = new VistaFalsa();
            vista.datos = DATOS;
            ClienteFalso cliente = new ClienteFalso();
            cliente.reprogramacion = "C5";

            new ControladorReprogramarCitaImpl(vista, cliente).reprogramarCita();

            assertEquals("Cita reprogramada, pero sin aviso", vista.aviso);
            assertNull(vista.exito);
            assertEquals(List.of(), vista.errores);
        }

        @Test
        @DisplayName("CdU6-CC-03: un fallo al confirmar el aviso no se presenta como no entregado")
        void resultadoParcialNoConfirmado() {
            VistaFalsa vista = new VistaFalsa();
            vista.datos = DATOS;
            ClienteFalso cliente = new ClienteFalso();
            cliente.reprogramacion = "C6";

            new ControladorReprogramarCitaImpl(vista, cliente).reprogramarCita();

            assertEquals("Cita reprogramada, entrega no confirmada", vista.aviso);
            assertNull(vista.exito);
            assertEquals(List.of(), vista.errores);
        }
    }

    /** V: datos de la vista; C: respuesta del cliente; R: nueva búsqueda (apartado 4.8). */
    private static void comprobarReprogramacion(String id, String entradas, String esperado) {
        String[] codigos = entradas.trim().split(" ");
        VistaFalsa vista = new VistaFalsa();
        ClienteFalso cliente = new ClienteFalso();
        ControladorReprogramarCita controlador = new ControladorReprogramarCitaImpl(vista, cliente);
        // Precondición: se ha buscado FICTICIO-001.
        vista.texto = "FICTICIO-001";
        controlador.buscarCitas();
        vista.reiniciar();
        cliente.textosBuscados.clear();

        vista.datos = codigos[0].equals("V1") ? DATOS : null;
        cliente.reprogramacion = codigos[1];
        cliente.busqueda = codigos[2].equals("R1") ? "L1" : "L3";

        if (esperado.equals("IAE")) {
            assertThrows(IllegalArgumentException.class, controlador::reprogramarCita, id);
            return;
        }
        controlador.reprogramarCita();

        switch (esperado) {
            case "INCOMPLETOS" -> {
                assertEquals(List.of(ControladorReprogramarCitaImpl.MENSAJE_DATOS_INCOMPLETOS), vista.errores, id);
                assertEquals(0, cliente.reprogramaciones.size(), id + ": no debe llamar al cliente");
                assertNull(vista.exito, id);
            }
            case "EXITO+SIN_CONEXION" -> {
                assertEquals(EXITO, vista.exito, id);
                assertEquals(List.of(ControladorReprogramarCitaImpl.MENSAJE_SIN_CONEXION), vista.errores, id);
                assertEquals(List.of("FICTICIO-001"), cliente.textosBuscados, id);
            }
            case "ERROR" -> {
                assertEquals(List.of(RECHAZO), vista.errores, id);
                assertNull(vista.exito, id);
                assertNull(vista.citasMostradas, id + ": no debe refrescar la tabla");
            }
            case "SIN_CONEXION" -> {
                assertEquals(List.of(ControladorReprogramarCitaImpl.MENSAJE_SIN_CONEXION), vista.errores, id);
                assertNull(vista.exito, id);
            }
            default -> fail(id + ": resultado esperado desconocido: " + esperado);
        }
        if (codigos[0].equals("V1")) {
            assertEquals(List.of(DATOS), cliente.reprogramaciones, id + ": el cliente recibe los datos una vez");
        }
    }

    /** Q: texto de la vista; L: respuesta del cliente (apartado 4.8). */
    private static void comprobarBusqueda(String id, String entradas, String esperado) {
        String[] codigos = entradas.trim().split(" ");
        VistaFalsa vista = new VistaFalsa();
        ClienteFalso cliente = new ClienteFalso();
        vista.texto = switch (codigos[0]) {
            case "Q1" -> "FICTICIO-001";
            case "Q2" -> null;
            case "Q3" -> "";
            default -> " ";
        };
        cliente.busqueda = codigos[1];

        new ControladorReprogramarCitaImpl(vista, cliente).buscarCitas();

        switch (esperado) {
            case "BUSQUEDA_VACIA" -> {
                assertEquals(List.of(ControladorReprogramarCitaImpl.MENSAJE_BUSQUEDA_VACIA), vista.errores, id);
                assertEquals(List.of(), cliente.textosBuscados, id + ": no debe llamar al cliente");
            }
            case "SIN_CONEXION" ->
                    assertEquals(List.of(ControladorReprogramarCitaImpl.MENSAJE_SIN_CONEXION), vista.errores, id);
            default -> fail(id + ": resultado esperado desconocido: " + esperado);
        }
    }

    private static final class VistaFalsa implements VistaReprogramarCita {
        String texto;
        DatosReprogramacionCita datos;
        List<CitaPaciente> citasMostradas;
        String exito;
        String aviso;
        List<String> errores = new ArrayList<>();

        void reiniciar() {
            citasMostradas = null;
            exito = null;
            aviso = null;
            errores = new ArrayList<>();
        }

        @Override
        public String obtenerTextoBusqueda() {
            return texto;
        }

        @Override
        public void mostrarCitas(List<CitaPaciente> citas) {
            citasMostradas = citas;
        }

        @Override
        public DatosReprogramacionCita obtenerDatos() {
            return datos;
        }

        @Override
        public void mostrarExito(String mensaje) {
            exito = mensaje;
        }

        @Override
        public void mostrarAviso(String mensaje) {
            aviso = mensaje;
        }

        @Override
        public void mostrarError(String mensaje) {
            errores.add(mensaje);
        }
    }

    /** Responde según C (reprogramar) y L (buscar) del apartado 4.8, y guarda lo que recibe. */
    private static final class ClienteFalso implements ClienteReprogramacionCitas {
        String reprogramacion = "C1";
        String busqueda = "L1";
        final List<DatosReprogramacionCita> reprogramaciones = new ArrayList<>();
        final List<String> textosBuscados = new ArrayList<>();

        @Override
        public List<CitaPaciente> buscarCitas(String idCitaODni) {
            textosBuscados.add(idCitaODni);
            return switch (busqueda) {
                case "L1" -> CITAS;
                case "L2" -> List.of();
                case "L3" -> throw new ErrorComunicacionException("Servidor no disponible", null);
                default -> null;
            };
        }

        @Override
        public ResultadoReprogramacion reprogramarCita(DatosReprogramacionCita datos) {
            reprogramaciones.add(datos);
            return switch (reprogramacion) {
                case "C1" -> new ResultadoReprogramacion(true, EXITO, EstadoNotificacionReprogramacion.ENVIADA);
                case "C2" -> new ResultadoReprogramacion(false, RECHAZO);
                case "C3" -> throw new ErrorComunicacionException("Servidor no disponible", null);
                case "C4" -> null;
                case "C5" -> new ResultadoReprogramacion(true, "Cita reprogramada, pero sin aviso",
                        EstadoNotificacionReprogramacion.NO_ENVIADA);
                case "C6" -> new ResultadoReprogramacion(true, "Cita reprogramada, entrega no confirmada",
                        EstadoNotificacionReprogramacion.NO_CONFIRMADA);
                default -> throw new IllegalArgumentException("fallo no previsto");
            };
        }
    }
}
