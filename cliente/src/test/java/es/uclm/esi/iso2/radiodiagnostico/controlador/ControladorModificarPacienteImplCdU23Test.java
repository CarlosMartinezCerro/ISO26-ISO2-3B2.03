package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.paciente.ClienteModificacionPacientes;
import es.uclm.esi.iso2.radiodiagnostico.paciente.DatosModificacionPaciente;
import es.uclm.esi.iso2.radiodiagnostico.paciente.DatosPaciente;
import es.uclm.esi.iso2.radiodiagnostico.paciente.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.paciente.ResultadoPaciente;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaModificarPaciente;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU23, unidades CB ({@code buscar}), CG ({@code guardar}) y CC (constructor), con vista y cliente
 * falsos. Diseño: docs/testing/CdU23-diseno-pruebas.md (4.6, 6.3 y 7.2).
 */
@DisplayName("CdU23 · ControladorModificarPacienteImpl")
class ControladorModificarPacienteImplCdU23Test {

    private static final String DNI = "12345678Z";
    private static final DatosPaciente PACIENTE =
            new DatosPaciente(DNI, "Ana", "Pérez Ruiz", LocalDate.of(1985, 3, 2), "600000000");
    private static final DatosModificacionPaciente V1 =
            new DatosModificacionPaciente("Lucía", "García López", LocalDate.of(1990, 5, 10), "600111222");

    private final VistaFalsa vista = new VistaFalsa();
    private final ClienteFalso cliente = new ClienteFalso();
    private final ControladorModificarPacienteImpl controlador = new ControladorModificarPacienteImpl(vista, cliente);

    @Nested
    @DisplayName("CB, CG y CC · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CB: buscar con cada respuesta del cliente")
        @CsvSource({"CB-PW-01, K1, PACIENTE", "CB-PW-02, K2, RECHAZO", "CB-PW-03, K3, NO_ENCONTRADO",
                "CB-PW-04, K4, SIN_CONEXION", "CB-PW-05, K5, SIN_CONEXION", "CB-PW-06, K6, RECHAZO"})
        void buscarEachUse(String id, String respuesta, String esperado) {
            vista.dni = DNI;
            cliente.respuestaConsulta = respuesta;

            controlador.buscar();

            assertEquals(List.of(DNI), cliente.consultas, id);
            switch (esperado) {
                case "PACIENTE" -> {
                    assertEquals(List.of(PACIENTE), vista.mostrados, id);
                    assertEquals(List.of(), vista.errores, id);
                }
                case "RECHAZO" -> assertEquals(List.of(respuesta.equals("K6") ? "Sin datos." : "El campo dni es obligatorio."),
                        vista.errores, id);
                case "NO_ENCONTRADO" -> assertEquals(List.of("No existe ningún paciente con el DNI 12345678Z."),
                        vista.errores, id);
                default -> assertEquals(List.of(ControladorModificarPacienteImpl.MENSAJE_SIN_CONEXION),
                        vista.errores, id);
            }
            if (!esperado.equals("PACIENTE")) {
                assertEquals(List.of(), vista.mostrados, id);
            }
        }

        @Test
        @DisplayName("CB-EU-07: sin DNI: aviso sin llamar al servidor")
        void buscarSinDniEachUse() {
            vista.dni = null;

            controlador.buscar();

            assertEquals(List.of(ControladorModificarPacienteImpl.MENSAJE_SIN_DNI), vista.errores);
            assertEquals(List.of(), cliente.consultas);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CG: guardar tras buscar, con cada respuesta del cliente")
        @CsvSource({"CG-PW-01, M1, EXITO", "CG-PW-02, M2, RECHAZO", "CG-PW-03, M3, NO_ENCONTRADO",
                "CG-PW-04, M4, SIN_CONEXION", "CG-PW-05, M5, SIN_CONEXION"})
        void guardarEachUse(String id, String respuesta, String esperado) {
            buscarPaciente();
            vista.datos = V1;
            cliente.respuestaModificacion = respuesta;

            controlador.guardar();

            assertEquals(List.of(DNI + " " + V1), cliente.modificaciones, id);
            switch (esperado) {
                case "EXITO" -> {
                    assertEquals(List.of("Datos modificados."), vista.exitos, id);
                    assertEquals(List.of(), vista.errores, id);
                }
                case "RECHAZO" -> assertEquals(List.of("El campo nombre es obligatorio."), vista.errores, id);
                case "NO_ENCONTRADO" -> assertEquals(List.of("No existe ningún paciente con el DNI 12345678Z."),
                        vista.errores, id);
                default -> assertEquals(List.of(ControladorModificarPacienteImpl.MENSAJE_SIN_CONEXION),
                        vista.errores, id);
            }
        }

        @Test
        @DisplayName("CG-EU-06: guardar sin haber buscado: aviso sin llamar al servidor")
        void guardarSinBuscarEachUse() {
            vista.dni = DNI;
            vista.datos = V1;

            controlador.guardar();

            assertEquals(List.of(ControladorModificarPacienteImpl.MENSAJE_BUSQUE_PRIMERO), vista.errores);
            assertEquals(List.of(), cliente.modificaciones);
        }

        @Test
        @DisplayName("CG-EU-07: datos incompletos o fecha no válida: aviso sin llamar al servidor")
        void guardarDatosIncompletosEachUse() {
            buscarPaciente();
            vista.datos = null;

            controlador.guardar();

            assertEquals(List.of(ControladorModificarPacienteImpl.MENSAJE_DATOS_INCOMPLETOS), vista.errores);
            assertEquals(List.of(), cliente.modificaciones);
        }

        @Test
        @DisplayName("CG-EU-08: el DNI se cambia después de buscar: hay que volver a buscar")
        void dniCambiadoEachUse() {
            buscarPaciente();
            vista.dni = "00000000T";
            vista.datos = V1;

            controlador.guardar();

            assertEquals(List.of(ControladorModificarPacienteImpl.MENSAJE_BUSQUE_PRIMERO), vista.errores);
            assertEquals(List.of(), cliente.modificaciones);
        }

        @Test
        @DisplayName("CC-EU-01: la vista es obligatoria")
        void vistaNulaEachUse() {
            assertThrows(NullPointerException.class, () -> new ControladorModificarPacienteImpl(null, cliente));
        }

        @Test
        @DisplayName("CC-EU-02: el cliente es obligatorio")
        void clienteNuloEachUse() {
            assertThrows(NullPointerException.class, () -> new ControladorModificarPacienteImpl(vista, null));
        }
    }

    @Nested
    @DisplayName("CB y CG · Conjetura de errores y decisiones")
    class Pairwise {

        @Test
        @DisplayName("CG-CJ-01: el DNI solo cambia de minúscula a mayúscula: se guarda igual")
        void dniEnMinusculaTrasBuscar() {
            vista.dni = "12345678z";
            cliente.respuestaConsulta = "K1";
            controlador.buscar();
            vista.dni = DNI;
            vista.datos = V1;
            cliente.respuestaModificacion = "M1";

            controlador.guardar();

            assertEquals(List.of("12345678z " + V1), cliente.modificaciones);
        }

        @Test
        @DisplayName("CG-CJ-02: tras «no encontrado» al guardar, hay que volver a buscar")
        void noEncontradoObligaABuscar() {
            buscarPaciente();
            vista.datos = V1;
            cliente.respuestaModificacion = "M3";
            controlador.guardar();
            vista.errores.clear();

            controlador.guardar();

            assertEquals(List.of(ControladorModificarPacienteImpl.MENSAJE_BUSQUE_PRIMERO), vista.errores);
            assertEquals(1, cliente.modificaciones.size());
        }

        @Test
        @DisplayName("CG-CJ-03: una búsqueda fallida anula la anterior")
        void busquedaFallidaAnulaLaAnterior() {
            buscarPaciente();
            cliente.respuestaConsulta = "K3";
            controlador.buscar();
            vista.errores.clear();
            vista.datos = V1;

            controlador.guardar();

            assertEquals(List.of(ControladorModificarPacienteImpl.MENSAJE_BUSQUE_PRIMERO), vista.errores);
            assertEquals(List.of(), cliente.modificaciones);
        }

        @Test
        @DisplayName("CG-CJ-04: tras guardar se puede volver a guardar sin buscar otra vez")
        void guardarDosVeces() {
            buscarPaciente();
            vista.datos = V1;
            cliente.respuestaModificacion = "M1";

            controlador.guardar();
            controlador.guardar();

            assertEquals(2, cliente.modificaciones.size());
            assertEquals(List.of(), vista.errores);
        }

        @Test
        @DisplayName("CG-CJ-05: el DNI se borra después de buscar")
        void dniBorradoTrasBuscar() {
            buscarPaciente();
            vista.dni = null;
            vista.datos = V1;

            controlador.guardar();

            assertEquals(List.of(ControladorModificarPacienteImpl.MENSAJE_BUSQUE_PRIMERO), vista.errores);
            assertEquals(List.of(), cliente.modificaciones);
        }
    }

    private void buscarPaciente() {
        vista.dni = DNI;
        cliente.respuestaConsulta = "K1";
        controlador.buscar();
        vista.mostrados.clear();
    }

    private static final class VistaFalsa implements VistaModificarPaciente {

        String dni;
        DatosModificacionPaciente datos;
        final List<DatosPaciente> mostrados = new ArrayList<>();
        final List<String> exitos = new ArrayList<>();
        final List<String> errores = new ArrayList<>();
        int limpiezas;

        @Override
        public String obtenerDni() {
            return dni;
        }

        @Override
        public DatosModificacionPaciente obtenerDatos() {
            return datos;
        }

        @Override
        public void mostrarPaciente(DatosPaciente paciente) {
            mostrados.add(paciente);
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

    /** Responde según los códigos K (consultar) y M (modificar) del apartado 4.6 del diseño. */
    private static final class ClienteFalso implements ClienteModificacionPacientes {

        String respuestaConsulta;
        String respuestaModificacion;
        final List<String> consultas = new ArrayList<>();
        final List<String> modificaciones = new ArrayList<>();

        @Override
        public ResultadoPaciente consultar(String dni) {
            consultas.add(dni);
            return switch (respuestaConsulta) {
                case "K1" -> new ResultadoPaciente(true, false, "Paciente Ana Pérez Ruiz.", PACIENTE);
                case "K2" -> new ResultadoPaciente(false, false, "El campo dni es obligatorio.", null);
                case "K3" -> new ResultadoPaciente(false, true, "No existe ningún paciente con el DNI 12345678Z.", null);
                case "K4" -> throw new ErrorComunicacionException("Sin conexión", null);
                case "K5" -> null;
                case "K6" -> new ResultadoPaciente(true, false, "Sin datos.", null);
                default -> throw new IllegalArgumentException(respuestaConsulta);
            };
        }

        @Override
        public ResultadoPaciente modificar(String dni, DatosModificacionPaciente datos) {
            modificaciones.add(dni + " " + datos);
            return switch (respuestaModificacion) {
                case "M1" -> new ResultadoPaciente(true, false, "Datos modificados.", PACIENTE);
                case "M2" -> new ResultadoPaciente(false, false, "El campo nombre es obligatorio.", null);
                case "M3" -> new ResultadoPaciente(false, true, "No existe ningún paciente con el DNI 12345678Z.", null);
                case "M4" -> throw new ErrorComunicacionException("Sin conexión", null);
                case "M5" -> null;
                default -> throw new IllegalArgumentException(respuestaModificacion);
            };
        }
    }
}
