package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteCambioCitas;
import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteCitas;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosAsignacionCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosCambioCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoAsignacion;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoCambioCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.SolicitudPendiente;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaSolicitarCambioCita;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU3 · ControladorSolicitarCambioCitaImpl")
class ControladorSolicitarCambioCitaImplCdU3Test {

    private static final String DNI = "12345678Z";
    private static final LocalDateTime FUTURA = LocalDateTime.now().plusYears(5);
    private static final CitaPaciente CITA = cita("CITA-1", DNI, FUTURA, "ASIGNADA");
    private static final DatosCambioCita DATOS = new DatosCambioCita(
            DNI, FUTURA.plusDays(1), "Motivo");

    @Nested
    @DisplayName("CC · Cargar citas · Each use")
    class CargarEachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CC-EU · Validación y respuestas de carga")
        @CsvFileSource(resources = "/cdu3/controlador-cargar-each.csv", delimiter = '|',
                numLinesToSkip = 1)
        void cargarEachUse(String id, String escenario) {
            VistaFalsa vista = new VistaFalsa();
            ClienteCitasFalso cliente = new ClienteCitasFalso();
            switch (escenario) {
                case "DNI_NULL" -> vista.dni = null;
                case "DNI_BLANK" -> vista.dni = " \t ";
                case "EMPTY" -> {
                    vista.dni = DNI;
                    cliente.citas = List.of();
                }
                case "ERROR_COM" -> {
                    vista.dni = DNI;
                    cliente.error = new ErrorComunicacionException(
                            "servidor caído", new IOException("sin conexión"));
                }
                case "MIXED" -> {
                    vista.dni = " " + DNI + " ";
                    cliente.citas = List.of(
                            cita("CITA-A", DNI, LocalDateTime.now().plusYears(5), "ASIGNADA"),
                            cita("CITA-B", DNI, LocalDateTime.now().plusYears(5), "CONFIRMADA"),
                            cita("CITA-C", DNI, LocalDateTime.now().minusYears(5), "ASIGNADA"),
                            cita("CITA-D", DNI, LocalDateTime.now().plusYears(5), "CANCELADA"),
                            cita("CITA-E", DNI, null, "CONFIRMADA"),
                            cita("CITA-F", DNI, LocalDateTime.now().plusYears(5), null));
                }
                default -> throw new IllegalArgumentException(escenario);
            }
            ControladorSolicitarCambioCitaImpl controlador =
                    controlador(vista, cliente, new ClienteCambioFalso("OK"),
                            Runnable::run, Runnable::run);

            controlador.cargarCitas();

            switch (escenario) {
                case "DNI_NULL", "DNI_BLANK" -> {
                    assertEquals("Indica el DNI del paciente.", vista.error, id);
                    assertEquals(0, cliente.llamadas, id);
                    assertNull(vista.citas, id);
                }
                case "EMPTY" -> {
                    assertEquals(List.of(), vista.citas, id);
                    assertNull(vista.error, id);
                    assertEquals(1, cliente.llamadas, id);
                }
                case "ERROR_COM" -> {
                    assertEquals("servidor caído", vista.error, id);
                    assertNull(vista.citas, id);
                }
                case "MIXED" -> {
                    assertEquals(DNI, cliente.dniRecibido, id);
                    assertEquals(List.of("CITA-A", "CITA-B"),
                            vista.citas.stream().map(CitaPaciente::id).toList(), id);
                }
                default -> throw new IllegalArgumentException(escenario);
            }
        }
    }

    @Nested
    @DisplayName("CC · Cargar citas · Pairwise")
    class CargarPairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CC-PW-01 a CC-PW-06")
        @CsvFileSource(resources = "/cdu3/controlador-cargar-pairwise.csv", delimiter = '|',
                numLinesToSkip = 1)
        void cargarPairwise(String id, String dniCode, String fecha, String estado,
                            String respuesta) {
            VistaFalsa vista = new VistaFalsa();
            vista.dni = dniCode.equals("VALIDO") ? DNI : " ";
            ClienteCitasFalso cliente = new ClienteCitasFalso();
            cliente.citas = List.of(cita("CITA-1", DNI,
                    fecha.equals("FUTURA") ? LocalDateTime.now().plusYears(5)
                            : LocalDateTime.now().minusYears(5), estado.equals("PERMITIDO")
                            ? "ASIGNADA" : "CANCELADA"));
            if (respuesta.equals("ERROR_COM")) {
                cliente.error = new ErrorComunicacionException(
                        "servidor caído", new IOException("sin conexión"));
            }

            controlador(vista, cliente, new ClienteCambioFalso("OK"),
                    Runnable::run, Runnable::run).cargarCitas();

            if (!dniCode.equals("VALIDO")) {
                assertEquals("Indica el DNI del paciente.", vista.error, id);
                assertEquals(0, cliente.llamadas, id);
            } else if (respuesta.equals("ERROR_COM")) {
                assertEquals("servidor caído", vista.error, id);
            } else if (fecha.equals("FUTURA") && estado.equals("PERMITIDO")) {
                assertEquals(List.of("CITA-1"),
                        vista.citas.stream().map(CitaPaciente::id).toList(), id);
            } else {
                assertEquals(List.of(), vista.citas, id);
            }
        }
    }

    @Nested
    @DisplayName("CS · Solicitar cambio · Each use")
    class SolicitarEachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CS-EU · Respuestas y precondiciones")
        @CsvFileSource(resources = "/cdu3/controlador-solicitar-each.csv", delimiter = '|',
                numLinesToSkip = 1)
        void solicitarEachUse(String id, String escenario) {
            if (escenario.equals("DUPLICATE")) {
                comprobarDoblePulsacion(id);
                return;
            }
            VistaFalsa vista = new VistaFalsa();
            ClienteCambioFalso cliente = new ClienteCambioFalso(escenario);
            switch (escenario) {
                case "NO_CITA" -> {
                    vista.cita = null;
                    vista.datos = DATOS;
                }
                case "NO_DATOS" -> {
                    vista.cita = CITA;
                    vista.datos = null;
                }
                case "DNI_DISTINTO" -> {
                    vista.cita = CITA;
                    vista.datos = new DatosCambioCita("87654321X", DATOS.fechaHoraPropuesta(), "Motivo");
                }
                default -> {
                    vista.cita = CITA;
                    vista.datos = DATOS;
                }
            }
            ControladorSolicitarCambioCitaImpl controlador =
                    controlador(vista, new ClienteCitasFalso(), cliente,
                            Runnable::run, Runnable::run);

            controlador.solicitarCambio();

            switch (escenario) {
                case "NO_CITA", "NO_DATOS" -> assertEquals(
                        "Selecciona una cita e indica la fecha, hora y motivo.", vista.error, id);
                case "DNI_DISTINTO" -> assertEquals(
                        "Carga las citas del mismo DNI indicado en la solicitud.", vista.error, id);
                case "OK" -> assertEquals("pendiente Identificador: CAMBIO-1.", vista.exito, id);
                case "RECHAZO" -> assertEquals("rechazado", vista.error, id);
                case "NULO" -> assertEquals(
                        "El servidor no ha devuelto ninguna respuesta.", vista.error, id);
                case "ERROR_COM" -> assertEquals("servidor caído", vista.error, id);
                default -> throw new IllegalArgumentException(escenario);
            }
            boolean datosValidos = !List.of("NO_CITA", "NO_DATOS", "DNI_DISTINTO").contains(escenario);
            assertEquals(datosValidos ? 1 : 0, cliente.llamadas, id);
            if (datosValidos) {
                assertEquals("CITA-1", cliente.idRecibido, id);
                assertEquals(DATOS, cliente.datosRecibidos, id);
            }
            if (escenario.equals("OK")) {
                assertNull(vista.error, id);
            }
        }
    }

    @Nested
    @DisplayName("CS · Solicitar cambio · Pairwise")
    class SolicitarPairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CS-PW-01 a CS-PW-10")
        @CsvFileSource(resources = "/cdu3/controlador-solicitar-pairwise.csv", delimiter = '|',
                numLinesToSkip = 1)
        void solicitarPairwise(String id, String citaCode, String datosCode, String dniCode,
                               String respuesta, String envio) {
            VistaFalsa vista = new VistaFalsa();
            vista.cita = citaCode.equals("NULA") ? null : CITA;
            vista.datos = datosCode.equals("NULOS") ? null
                    : new DatosCambioCita(dniCode.equals("IGUAL") ? DNI : "87654321X",
                    DATOS.fechaHoraPropuesta(), "Motivo");
            ClienteCambioFalso cliente = new ClienteCambioFalso(respuesta);
            Queue<Runnable> tareas = new ArrayDeque<>();
            Queue<Runnable> publicaciones = new ArrayDeque<>();
            ControladorSolicitarCambioCitaImpl controlador = controlador(
                    vista, new ClienteCitasFalso(), cliente, tareas::add, publicaciones::add);

            if (envio.equals("OCUPADO")) {
                vista.cita = CITA;
                vista.datos = DATOS;
                controlador.solicitarCambio();
                vista.error = null;
                vista.exito = null;
                vista.cita = citaCode.equals("NULA") ? null : CITA;
                vista.datos = datosCode.equals("NULOS") ? null
                        : new DatosCambioCita(dniCode.equals("IGUAL") ? DNI : "87654321X",
                        DATOS.fechaHoraPropuesta(), "Motivo");
            }

            controlador.solicitarCambio();

            if (envio.equals("OCUPADO")) {
                assertEquals(0, cliente.llamadas, id);
                assertNull(vista.error, id);
                assertNull(vista.exito, id);
                return;
            }

            boolean seEnvia = citaCode.equals("SELECCIONADA")
                    && datosCode.equals("VALIDOS") && dniCode.equals("IGUAL");
            assertEquals(seEnvia ? 1 : 0, tareas.size(), id);
            if (!seEnvia) {
                if (citaCode.equals("NULA") || datosCode.equals("NULOS")) {
                    assertEquals("Selecciona una cita e indica la fecha, hora y motivo.",
                            vista.error, id);
                } else {
                    assertEquals("Carga las citas del mismo DNI indicado en la solicitud.",
                            vista.error, id);
                }
                assertEquals(0, cliente.llamadas, id);
                return;
            }

            tareas.remove().run();
            publicaciones.remove().run();
            comprobarResultadoSolicitud(vista, respuesta, id);
            assertEquals(1, cliente.llamadas, id);
        }
    }

    @Nested
    @DisplayName("CS · Constructores")
    class Constructores {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CS-CN-01 a CS-CN-05 · Dependencias obligatorias")
        @CsvFileSource(resources = "/cdu3/controlador-constructores.csv", delimiter = '|',
                numLinesToSkip = 1)
        void dependenciasObligatorias(String id, String dependencia) {
            VistaSolicitarCambioCita vista = new VistaFalsa();
            ClienteCitas citas = new ClienteCitasFalso();
            ClienteCambioCitas cambios = new ClienteCambioFalso("OK");
            Executor ejecutor = Runnable::run;
            Consumer<Runnable> publicador = Runnable::run;
            switch (dependencia) {
                case "VISTA" -> vista = null;
                case "CITAS" -> citas = null;
                case "CAMBIOS" -> cambios = null;
                case "EXECUTOR" -> ejecutor = null;
                case "PUBLICADOR" -> publicador = null;
                default -> throw new IllegalArgumentException(dependencia);
            }
            VistaSolicitarCambioCita vistaFinal = vista;
            ClienteCitas citasFinal = citas;
            ClienteCambioCitas cambiosFinal = cambios;
            Executor ejecutorFinal = ejecutor;
            Consumer<Runnable> publicadorFinal = publicador;
            assertThrows(NullPointerException.class, () -> new ControladorSolicitarCambioCitaImpl(
                    vistaFinal, citasFinal, cambiosFinal, ejecutorFinal, publicadorFinal), id);
        }
    }

    private static void comprobarResultadoSolicitud(VistaFalsa vista, String respuesta, String id) {
        switch (respuesta) {
            case "OK" -> assertEquals("pendiente Identificador: CAMBIO-1.", vista.exito, id);
            case "RECHAZO" -> assertEquals("rechazado", vista.error, id);
            case "NULA" -> assertEquals(
                    "El servidor no ha devuelto ninguna respuesta.", vista.error, id);
            case "ERROR_COM" -> assertEquals("servidor caído", vista.error, id);
            default -> throw new IllegalArgumentException(respuesta);
        }
    }

    private static void comprobarDoblePulsacion(String id) {
        VistaFalsa vista = new VistaFalsa();
        ClienteCambioFalso cliente = new ClienteCambioFalso("OK");
        Queue<Runnable> tareas = new ArrayDeque<>();
        Queue<Runnable> publicaciones = new ArrayDeque<>();
        ControladorSolicitarCambioCitaImpl controlador = controlador(
                vista, new ClienteCitasFalso(), cliente, tareas::add, publicaciones::add);

        controlador.solicitarCambio();
        controlador.solicitarCambio();
        assertEquals(1, tareas.size(), id);
        assertEquals(0, cliente.llamadas, id);

        tareas.remove().run();
        controlador.solicitarCambio();
        assertEquals(1, cliente.llamadas, id);
        assertEquals(0, tareas.size(), id + ": sigue en curso hasta publicar la respuesta");

        publicaciones.remove().run();
        controlador.solicitarCambio();
        assertEquals(1, tareas.size(), id + ": permite una nueva petición tras finalizar");
        tareas.remove().run();
        publicaciones.remove().run();
        assertEquals(2, cliente.llamadas, id);
    }

    private static ControladorSolicitarCambioCitaImpl controlador(
            VistaSolicitarCambioCita vista, ClienteCitas citas, ClienteCambioCitas cambios,
            Executor executor, Consumer<Runnable> publicador) {
        return new ControladorSolicitarCambioCitaImpl(vista, citas, cambios, executor, publicador);
    }

    private static CitaPaciente cita(String id, String dni, LocalDateTime fecha, String estado) {
        return new CitaPaciente(id, "SOL-1", dni, "TAC", fecha, "SALA-1", estado);
    }

    private static final class VistaFalsa implements VistaSolicitarCambioCita {
        String dni = DNI;
        CitaPaciente cita = CITA;
        DatosCambioCita datos = DATOS;
        List<CitaPaciente> citas;
        String exito;
        String error;

        @Override public String obtenerDniPaciente() { return dni; }
        @Override public void mostrarCitas(List<CitaPaciente> citas) { this.citas = citas; }
        @Override public CitaPaciente obtenerCita() { return cita; }
        @Override public DatosCambioCita obtenerDatos() { return datos; }
        @Override public void mostrarExito(String mensaje) { exito = mensaje; }
        @Override public void mostrarError(String mensaje) { error = mensaje; }
    }

    private static final class ClienteCitasFalso implements ClienteCitas {
        List<CitaPaciente> citas = List.of();
        ErrorComunicacionException error;
        String dniRecibido;
        int llamadas;

        @Override public List<SolicitudPendiente> obtenerSolicitudesPendientes() {
            throw new UnsupportedOperationException();
        }
        @Override public ResultadoAsignacion asignarCita(DatosAsignacionCita datos) {
            throw new UnsupportedOperationException();
        }
        @Override public List<CitaPaciente> consultarCitas() { return citas; }
        @Override public List<CitaPaciente> consultarCitas(String dniPaciente) {
            llamadas++;
            dniRecibido = dniPaciente;
            if (error != null) {
                throw error;
            }
            return citas;
        }
    }

    private static final class ClienteCambioFalso implements ClienteCambioCitas {
        private final String respuesta;
        int llamadas;
        String idRecibido;
        DatosCambioCita datosRecibidos;

        ClienteCambioFalso(String respuesta) {
            this.respuesta = respuesta;
        }

        @Override
        public ResultadoCambioCita solicitarCambio(String idCita, DatosCambioCita datos) {
            llamadas++;
            idRecibido = idCita;
            datosRecibidos = datos;
            return switch (respuesta) {
                case "OK" -> new ResultadoCambioCita(true, "pendiente", "CAMBIO-1");
                case "RECHAZO" -> new ResultadoCambioCita(false, "rechazado", null);
                case "NULO", "NULA" -> null;
                case "ERROR_COM" -> throw new ErrorComunicacionException(
                        "servidor caído", new IOException("sin conexión"));
                default -> throw new IllegalArgumentException(respuesta);
            };
        }
    }
}
