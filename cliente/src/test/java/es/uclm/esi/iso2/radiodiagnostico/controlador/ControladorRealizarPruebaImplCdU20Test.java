package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteRealizacionPrueba;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosRealizacionPrueba;
import es.uclm.esi.iso2.radiodiagnostico.cita.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaRealizarPrueba;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU20 · ControladorRealizarPruebaImpl")
class ControladorRealizarPruebaImplCdU20Test {
    private VistaFalsa vista;
    private ClienteFalso cliente;
    private ControladorRealizarPruebaImpl controlador;

    private void preparar() {
        vista = new VistaFalsa();
        cliente = new ClienteFalso();
        controlador = new ControladorRealizarPruebaImpl(vista, cliente);
    }

    @Nested
    @DisplayName("Clases inválidas")
    class Constructores {
        @Test
        @DisplayName("CC-CT-01 · vista null se rechaza")
        void vistaObligatoria() {
            assertThrows(NullPointerException.class,
                    () -> new ControladorRealizarPruebaImpl(null, new ClienteFalso()));
        }

        @Test
        @DisplayName("CC-CT-02 · cliente null se rechaza")
        void clienteObligatorio() {
            assertThrows(NullPointerException.class,
                    () -> new ControladorRealizarPruebaImpl(new VistaFalsa(), null));
        }
    }

    @Nested
    @DisplayName("Each use")
    class EachUse {
        @Test
        @DisplayName("CC-EU-01 · muestra la cita obtenida al buscarla")
        void buscarCitaMuestraDatos() {
            preparar();
            vista.id = " cita-1 ";

            controlador.buscarCita();

            assertEquals("cita-1", cliente.idBuscado);
            assertEquals("12345678A", vista.cita.dniPaciente());
        }

        @Test
        @DisplayName("CC-EU-02 · envía incidencias y comunica éxito tras respuesta correcta")
        void registraRealizacion() {
            preparar();
            vista.id = "cita-1";
            vista.incidencias = "Retraso";
            controlador.buscarCita();

            controlador.registrarRealizacion();

            assertEquals("cita-1", cliente.idRegistrado);
            assertEquals("Retraso", cliente.datos.incidencias());
            assertTrue(vista.exito.contains("correctamente"));
            assertFalse(vista.envioEnCurso);
        }

        @Test
        @DisplayName("CC-EU-07 · registra sin incidencias")
        void registraConIncidenciasOpcionalesAusentes() {
            preparar();
            vista.id = "cita-1";
            controlador.buscarCita();
            vista.incidencias = null;

            controlador.registrarRealizacion();

            assertNull(cliente.datos.incidencias());
            assertTrue(vista.exito.contains("correctamente"));
        }
    }

    @Nested
    @DisplayName("Conjetura de errores y clases inválidas")
    class ErrorGuessing {
        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu20/controlador-error-guessing.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("CC-CJ · rechaza entrada inválida y comunica errores de búsqueda/registro")
        void rechazaSecuenciasInvalidas(String id, String tokenEntrada, String resultado) {
            preparar();
            if (tokenEntrada.equals("ID_NULO") || tokenEntrada.equals("ID_VACIO")
                    || tokenEntrada.equals("ID_ESPACIOS")) {
                vista.id = switch (tokenEntrada) {
                    case "ID_NULO" -> null;
                    case "ID_VACIO" -> "";
                    default -> "   ";
                };
                controlador.buscarCita();
                assertEquals("Indique el identificador de la cita.", vista.error);
                assertEquals(0, cliente.busquedas);
                return;
            }
            if (tokenEntrada.equals("ERROR_BUSQUEDA")) {
                vista.id = "cita-1";
                cliente.fallarBusqueda = true;
                controlador.buscarCita();
                assertEquals("Error al consultar la cita", vista.error);
                assertNull(vista.cita);
                assertEquals(0, cliente.registros);
                return;
            }
            if (!tokenEntrada.equals("SIN_BUSQUEDA")) {
                vista.id = "cita-1";
                controlador.buscarCita();
            }
            if (tokenEntrada.equals("CAMBIA_ID")) {
                vista.id = "otra-cita";
            }
            if (tokenEntrada.equals("ID_CAMBIA_NULO")) {
                vista.id = null;
            }
            if (tokenEntrada.startsWith("ERROR_REGISTRO")) {
                cliente.fallar = true;
                cliente.mensajeError = tokenEntrada.equals("ERROR_REGISTRO_NULO") ? null : "Error del servidor";
            }

            controlador.registrarRealizacion();

            if (resultado.equals("ERROR_SERVIDOR")) {
                assertEquals("Error del servidor", vista.error);
                assertNull(vista.exito);
            } else if (resultado.equals("ERROR_SIN_MENSAJE")) {
                assertTrue(vista.error.contains("No se ha podido completar"));
                assertNull(vista.exito);
            } else {
                assertTrue(vista.error.contains("Busque") || vista.error.contains("Vuelva a buscar"));
                assertEquals(0, cliente.registros);
            }
            assertFalse(vista.envioEnCurso);
        }

        @Test
        @DisplayName("CC-CJ-06 · ignora una llamada reentrante mientras el envío está activo")
        void evitaEnvioDuplicado() {
            preparar();
            vista.id = "cita-1";
            controlador.buscarCita();
            cliente.accionDuranteRegistro = controlador::registrarRealizacion;

            controlador.registrarRealizacion();

            assertEquals(1, cliente.registros);
            assertFalse(vista.envioEnCurso);
        }
    }

    private static CitaPaciente cita(String estado) {
        return new CitaPaciente("cita-1", "sol-1", "12345678A", "RM",
                LocalDateTime.of(2026, 11, 30, 10, 0), "Sala 1", estado);
    }

    private static final class VistaFalsa implements VistaRealizarPrueba {
        private String id;
        private String incidencias;
        private CitaPaciente cita;
        private String error;
        private String exito;
        private boolean envioEnCurso;
        @Override public String obtenerIdCita() { return id; }
        @Override public String obtenerIncidencias() { return incidencias; }
        @Override public void mostrarCita(CitaPaciente cita) { this.cita = cita; }
        @Override public void mostrarExito(String mensaje) { exito = mensaje; }
        @Override public void mostrarError(String mensaje) { error = mensaje; }
        @Override public void setEnvioEnCurso(boolean enCurso) { envioEnCurso = enCurso; }
    }

    private static final class ClienteFalso implements ClienteRealizacionPrueba {
        private boolean fallar;
        private boolean fallarBusqueda;
        private String mensajeError = "Error del servidor";
        private int busquedas;
        private int registros;
        private String idBuscado;
        private String idRegistrado;
        private DatosRealizacionPrueba datos;
        private Runnable accionDuranteRegistro;
        @Override public CitaPaciente buscarCita(String idCita) {
            busquedas++;
            idBuscado = idCita;
            if (fallarBusqueda) throw new ErrorComunicacionException("Error al consultar la cita", null);
            return cita("ASIGNADA");
        }
        @Override public CitaPaciente registrarRealizacion(String idCita, DatosRealizacionPrueba datos) {
            registros++;
            idRegistrado = idCita;
            this.datos = datos;
            if (accionDuranteRegistro != null) accionDuranteRegistro.run();
            if (fallar) throw new ErrorComunicacionException(mensajeError, null);
            return cita("REALIZADA");
        }
    }
}
