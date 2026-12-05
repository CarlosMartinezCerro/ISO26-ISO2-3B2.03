package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.paciente.ClienteModificacionPacientes;
import es.uclm.esi.iso2.radiodiagnostico.paciente.ClientePacientes;
import es.uclm.esi.iso2.radiodiagnostico.paciente.DatosAltaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.paciente.DatosPaciente;
import es.uclm.esi.iso2.radiodiagnostico.paciente.DatosModificacionPaciente;
import es.uclm.esi.iso2.radiodiagnostico.paciente.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.paciente.ResultadoAlta;
import es.uclm.esi.iso2.radiodiagnostico.paciente.ResultadoBaja;
import es.uclm.esi.iso2.radiodiagnostico.paciente.ResultadoPaciente;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaBajaPaciente;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU24 · ControladorBajaPacienteImpl")
class ControladorBajaPacienteImplCdU24Test {

    private static final String DNI = "12345678Z";
    private static final DatosPaciente PACIENTE =
            new DatosPaciente(DNI, "Ana", "Pérez Ruiz", LocalDate.of(1985, 3, 2), "600000000");

    @Nested
    @DisplayName("CB · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CB-B-EU-01 a CB-B-EU-06 · búsqueda")
        @CsvFileSource(resources = "/cdu24/controlador-buscar.csv", numLinesToSkip = 1)
        void buscarEachUse(String id, String codigoDni, String codigoRespuesta, String esperado) {
            VistaFalsa vista = new VistaFalsa();
            ClienteConsultaFalso consulta = new ClienteConsultaFalso();
            ClienteBajaFalso baja = new ClienteBajaFalso();
            ControladorBajaPacienteImpl controlador = new ControladorBajaPacienteImpl(vista, consulta, baja);
            vista.dni = codigoDni.equals("VACIO") ? null : DNI;
            consulta.respuesta = codigoRespuesta;

            controlador.buscar();

            assertEquals(1, vista.limpiezasPaciente, id);
            switch (esperado) {
                case "SIN_DNI" -> {
                    assertEquals(List.of(ControladorBajaPacienteImpl.MENSAJE_SIN_DNI), vista.errores, id);
                    assertEquals(0, consulta.llamadas, id);
                }
                case "PACIENTE" -> {
                    assertEquals(List.of(PACIENTE), vista.pacientesMostrados, id);
                    assertTrue(vista.errores.isEmpty(), id);
                    assertEquals(1, consulta.llamadas, id);
                }
                case "MENSAJE" -> {
                    assertEquals(List.of("No existe el paciente."), vista.errores, id);
                    assertTrue(vista.pacientesMostrados.isEmpty(), id);
                }
                case "MENSAJE_INCOMPLETO" -> {
                    assertEquals(List.of("Respuesta incompleta."), vista.errores, id);
                    assertTrue(vista.pacientesMostrados.isEmpty(), id);
                }
                case "SIN_CONEXION" -> {
                    assertEquals(List.of(ControladorBajaPacienteImpl.MENSAJE_SIN_CONEXION),
                            vista.errores, id);
                    assertTrue(vista.pacientesMostrados.isEmpty(), id);
                }
                default -> throw new IllegalArgumentException(esperado);
            }
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CB-EU-01 a CB-EU-04 · confirmación y resultado de baja")
        @CsvFileSource(resources = "/cdu24/controlador-baja-eachuse.csv", numLinesToSkip = 1)
        void bajaEachUse(String id, String codigoDni, boolean confirma, String codigoRespuesta,
                         String esperado) {
            VistaFalsa vista = new VistaFalsa();
            ClienteConsultaFalso consulta = new ClienteConsultaFalso();
            ClienteBajaFalso baja = new ClienteBajaFalso();
            ControladorBajaPacienteImpl controlador = new ControladorBajaPacienteImpl(vista, consulta, baja);
            prepararPacienteEncontrado(controlador, vista, consulta);
            vista.dni = codigoDni.equals("MINUSCULA") ? "12345678z" : DNI;
            vista.confirmacion = confirma;
            baja.respuesta = codigoRespuesta;
            vista.limpiezasPaciente = 0;
            vista.pacientesMostrados.clear();

            controlador.darDeBaja();

            switch (esperado) {
                case "EXITO" -> {
                    assertEquals(List.of("Paciente dado de baja."), vista.exitos, id);
                    assertEquals(1, vista.limpiezas, id);
                    assertNull(vista.dni, id);
                    assertEquals(1, baja.llamadas, id);
                }
                case "RECHAZO" -> {
                    assertEquals(List.of("No se pudo borrar."), vista.errores, id);
                    assertEquals(0, vista.limpiezas, id);
                    assertEquals(1, baja.llamadas, id);
                }
                case "SIN_CONEXION" -> {
                    assertEquals(List.of(ControladorBajaPacienteImpl.MENSAJE_SIN_CONEXION),
                            vista.errores, id);
                    assertEquals(0, vista.limpiezas, id);
                    assertEquals(1, baja.llamadas, id);
                }
                default -> throw new IllegalArgumentException(esperado);
            }
            assertEquals(List.of(true, false), vista.envios, id);
            assertEquals(1, vista.confirmaciones, id);
        }

        @Test
        @DisplayName("CB-EU-01 · DNI solo distinto en mayúsculas permite confirmar")
        void dniConDistintaMayuscula() {
            VistaFalsa vista = new VistaFalsa();
            ClienteConsultaFalso consulta = new ClienteConsultaFalso();
            ClienteBajaFalso baja = new ClienteBajaFalso();
            ControladorBajaPacienteImpl controlador = new ControladorBajaPacienteImpl(vista, consulta, baja);
            prepararPacienteEncontrado(controlador, vista, consulta);
            vista.dni = "12345678z";
            baja.respuesta = "OK";

            controlador.darDeBaja();

            assertEquals(List.of(DNI), baja.dnis);
            assertEquals(List.of("Paciente dado de baja."), vista.exitos);
        }

        @Test
        @DisplayName("CB-EU-06 · sin paciente buscado no se confirma ni llama al servidor")
        void darDeBajaSinBuscar() {
            VistaFalsa vista = new VistaFalsa();
            ClienteConsultaFalso consulta = new ClienteConsultaFalso();
            ClienteBajaFalso baja = new ClienteBajaFalso();
            vista.dni = DNI;
            ControladorBajaPacienteImpl controlador = new ControladorBajaPacienteImpl(vista, consulta, baja);

            controlador.darDeBaja();

            assertEquals(List.of(ControladorBajaPacienteImpl.MENSAJE_BUSQUE_PRIMERO), vista.errores);
            assertEquals(0, vista.confirmaciones);
            assertEquals(0, baja.llamadas);
        }
    }

    @Nested
    @DisplayName("CB · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CB-PW-01 a CB-PW-08 · modelo de baja")
        @CsvFileSource(resources = "/cdu24/controlador-baja-pairwise.csv", numLinesToSkip = 1)
        void bajaPairwise(String id, String paciente, String codigoDni, boolean confirma,
                          String codigoRespuesta) {
            VistaFalsa vista = new VistaFalsa();
            ClienteConsultaFalso consulta = new ClienteConsultaFalso();
            ClienteBajaFalso baja = new ClienteBajaFalso();
            ControladorBajaPacienteImpl controlador = new ControladorBajaPacienteImpl(vista, consulta, baja);
            if (paciente.equals("ENCONTRADO")) {
                prepararPacienteEncontrado(controlador, vista, consulta);
                vista.limpiezasPaciente = 0;
            }
            vista.dni = codigoDni.equals("CAMBIADO") ? "87654321X" : DNI;
            vista.confirmacion = confirma;
            baja.respuesta = codigoRespuesta;

            controlador.darDeBaja();

            if (paciente.equals("NO_BUSCADO")) {
                assertEquals(List.of(ControladorBajaPacienteImpl.MENSAJE_BUSQUE_PRIMERO),
                        vista.errores, id);
                assertEquals(0, baja.llamadas, id);
            } else if (codigoDni.equals("CAMBIADO")) {
                assertEquals(List.of(ControladorBajaPacienteImpl.MENSAJE_BUSQUE_PRIMERO),
                        vista.errores, id);
                assertEquals(1, vista.limpiezasPaciente, id);
                assertEquals(0, baja.llamadas, id);
            } else if (!confirma) {
                assertTrue(vista.errores.isEmpty(), id);
                assertTrue(vista.exitos.isEmpty(), id);
                assertEquals(0, baja.llamadas, id);
            } else {
                assertEquals("RECHAZO".equals(codigoRespuesta) ? List.of("No se pudo borrar.") : List.of(),
                        vista.errores, id);
                assertEquals(1, baja.llamadas, id);
            }
        }
    }

    @Nested
    @DisplayName("CB · Valores límite")
    class ValoresLimite {

        @Test
        @DisplayName("CB-EU-05 · DNI vacío después de buscar invalida el paciente")
        void dniVacioTrasBuscar() {
            VistaFalsa vista = new VistaFalsa();
            ClienteConsultaFalso consulta = new ClienteConsultaFalso();
            ClienteBajaFalso baja = new ClienteBajaFalso();
            ControladorBajaPacienteImpl controlador = new ControladorBajaPacienteImpl(vista, consulta, baja);
            prepararPacienteEncontrado(controlador, vista, consulta);
            vista.limpiezasPaciente = 0;
            vista.dni = null;

            controlador.darDeBaja();

            assertEquals(List.of(ControladorBajaPacienteImpl.MENSAJE_BUSQUE_PRIMERO), vista.errores);
            assertEquals(1, vista.limpiezasPaciente);
            assertEquals(0, baja.llamadas);
        }
    }

    @Nested
    @DisplayName("CB · Constructor")
    class Constructor {

        @Test
        @DisplayName("CB-EU-07 · cada dependencia es obligatoria")
        void dependenciasObligatorias() {
            VistaFalsa vista = new VistaFalsa();
            ClienteConsultaFalso consulta = new ClienteConsultaFalso();
            ClienteBajaFalso baja = new ClienteBajaFalso();

            assertThrows(NullPointerException.class,
                    () -> new ControladorBajaPacienteImpl(null, consulta, baja));
            assertThrows(NullPointerException.class,
                    () -> new ControladorBajaPacienteImpl(vista, null, baja));
            assertThrows(NullPointerException.class,
                    () -> new ControladorBajaPacienteImpl(vista, consulta, null));
        }
    }

    private static void prepararPacienteEncontrado(ControladorBajaPacienteImpl controlador,
                                                    VistaFalsa vista, ClienteConsultaFalso consulta) {
        vista.dni = DNI;
        consulta.respuesta = "PACIENTE";
        controlador.buscar();
        vista.errores.clear();
        vista.exitos.clear();
        vista.pacientesMostrados.clear();
    }

    private static final class VistaFalsa implements VistaBajaPaciente {
        private String dni;
        private boolean confirmacion = true;
        private int limpiezasPaciente;
        private int limpiezas;
        private int confirmaciones;
        private final List<DatosPaciente> pacientesMostrados = new ArrayList<>();
        private final List<String> errores = new ArrayList<>();
        private final List<String> exitos = new ArrayList<>();
        private final List<Boolean> envios = new ArrayList<>();

        @Override
        public String obtenerDni() {
            return dni;
        }

        @Override
        public void mostrarPaciente(DatosPaciente paciente) {
            pacientesMostrados.add(paciente);
        }

        @Override
        public void limpiarPaciente() {
            limpiezasPaciente++;
            pacientesMostrados.clear();
        }

        @Override
        public void limpiar() {
            limpiezas++;
            dni = null;
            limpiarPaciente();
        }

        @Override
        public boolean confirmarBaja(DatosPaciente paciente) {
            confirmaciones++;
            assertEquals(PACIENTE, paciente);
            return confirmacion;
        }

        @Override
        public void establecerEnviando(boolean enviando) {
            envios.add(enviando);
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

    private static final class ClienteConsultaFalso implements ClienteModificacionPacientes {
        private String respuesta;
        private int llamadas;
        private final List<String> dnis = new ArrayList<>();

        @Override
        public ResultadoPaciente consultar(String dni) {
            llamadas++;
            dnis.add(dni);
            return switch (respuesta) {
                case "PACIENTE" -> new ResultadoPaciente(true, false, "Paciente encontrado.", PACIENTE);
                case "ERROR" -> new ResultadoPaciente(false, false, "No existe el paciente.", null);
                case "NULO" -> null;
                case "EXCEPCION" -> throw new ErrorComunicacionException("sin conexión", null);
                case "CORRECTO_SIN_PACIENTE" ->
                    new ResultadoPaciente(true, false, "Respuesta incompleta.", null);
                default -> throw new IllegalArgumentException(respuesta);
            };
        }

        @Override
        public ResultadoPaciente modificar(String dni, DatosModificacionPaciente datos) {
            throw new UnsupportedOperationException();
        }
    }

    private static final class ClienteBajaFalso implements ClientePacientes {
        private String respuesta;
        private int llamadas;
        private final List<String> dnis = new ArrayList<>();

        @Override
        public ResultadoAlta darDeAlta(DatosAltaPaciente datos) {
            throw new UnsupportedOperationException();
        }

        @Override
        public ResultadoBaja darDeBaja(String dni) {
            llamadas++;
            dnis.add(dni);
            return switch (respuesta) {
                case "OK" -> new ResultadoBaja(true, "Paciente dado de baja.");
                case "RECHAZO" -> new ResultadoBaja(false, "No se pudo borrar.");
                case "NULO" -> null;
                case "EXCEPCION" -> throw new ErrorComunicacionException(
                        "sin conexión", new IOException("sin conexión"));
                default -> throw new IllegalArgumentException(respuesta);
            };
        }
    }
}
