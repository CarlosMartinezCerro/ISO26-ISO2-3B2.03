package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.informe.ClienteInformes;
import es.uclm.esi.iso2.radiodiagnostico.informe.DatosCreacionInforme;
import es.uclm.esi.iso2.radiodiagnostico.informe.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.informe.Informe;
import es.uclm.esi.iso2.radiodiagnostico.informe.InformeResumen;
import es.uclm.esi.iso2.radiodiagnostico.informe.InformeRespuesta;
import es.uclm.esi.iso2.radiodiagnostico.informe.ResultadoAntecedentes;
import es.uclm.esi.iso2.radiodiagnostico.informe.ResultadoCreacionInforme;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaCrearInforme;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

class ControladorCrearInformeImplCdU16Test {

    private VistaFalsa vista;
    private ClienteFalso cliente;
    private ControladorCrearInformeImpl controlador;

    @BeforeEach
    void preparar() {
        vista = new VistaFalsa();
        cliente = new ClienteFalso();
        controlador = new ControladorCrearInformeImpl(vista, cliente);
        vista.informe = informeValido();
    }

    @Nested
    @DisplayName("Each use")
    class EachUse {

        @Test
        @DisplayName("CC-E01: informe nulo informa del error sin llamar al cliente")
        void informeNulo() {
            vista.informe = null;

            controlador.crearInforme();

            assertEquals("Complete los datos obligatorios del informe.", vista.error);
            assertEquals(0, cliente.llamadasCrear);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CC-E02/03: trata la respuesta de creación")
        @CsvFileSource(resources = "/cdu16/controlador-cliente-crear.csv",
                numLinesToSkip = 1, encoding = "UTF-8")
        void procesaResultadoCrear(String caso, boolean correcto, String mensaje) {
            cliente.resultadoCreacion = new ResultadoCreacionInforme(correcto, mensaje, null);

            controlador.crearInforme();

            assertEquals(1, cliente.llamadasCrear);
            assertEquals("87654321B", cliente.datosCreacion.dniPaciente());
            assertEquals("Radiologia", cliente.datosCreacion.especialidad());
            if (correcto) {
                assertEquals(mensaje, vista.exito);
                assertTrue(vista.limpiada);
            } else {
                assertEquals(mensaje, vista.error);
                assertFalse(vista.limpiada);
            }
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CA-E01/03: carga antecedentes o informa el rechazo")
        @CsvFileSource(resources = "/cdu16/controlador-cliente-antecedentes.csv",
                numLinesToSkip = 1, encoding = "UTF-8")
        void procesaResultadoAntecedentes(String caso, boolean correcto,
                String antecedentes, String historial) {
            cliente.resultadoAntecedentes =
                    new ResultadoAntecedentes(correcto, "respuesta", texto(antecedentes),
                            texto(historial));

            controlador.consultarAntecedentes("87654321B", "Radiologia");

            assertEquals(1, cliente.llamadasAntecedentes);
            if (correcto) {
                assertEquals(texto(antecedentes), vista.antecedentes);
                assertEquals(texto(historial), vista.historial);
                assertTrue(vista.habilitados);
            } else {
                assertEquals("respuesta", vista.error);
                assertFalse(vista.habilitados);
            }
        }
    }

    @Nested
    @DisplayName("Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CC-PW: conserva los campos del informe en el DTO")
        @CsvFileSource(resources = "/cdu16/controlador-cliente-crear-pairwise.csv",
                numLinesToSkip = 1, encoding = "UTF-8")
        void conservaCamposPairwise(String caso, String dni, String especialidad,
                String consulta, String diagnostico, String fecha, String alta) {
            vista.informe = new Informe(
                    "12345678A",
                    valor(dni, "87654321B"),
                    valor(especialidad, "Radiologia"),
                    "",
                    valor(consulta, "Consulta"),
                    valor(diagnostico, "Diagnostico"),
                    "",
                    "",
                    "TRUE".equals(alta),
                    "V".equals(fecha) ? LocalDate.of(2025, 3, 1) : null,
                    "");
            cliente.resultadoCreacion = new ResultadoCreacionInforme(true, "ok", null);

            controlador.crearInforme();

            assertEquals(vista.informe.dniPaciente(), cliente.datosCreacion.dniPaciente());
            assertEquals(vista.informe.especialidad(), cliente.datosCreacion.especialidad());
            assertEquals(vista.informe.consultaActual(), cliente.datosCreacion.consultaActual());
            assertEquals(vista.informe.diagnostico(), cliente.datosCreacion.diagnostico());
            assertEquals(vista.informe.fecha(), cliente.datosCreacion.fecha());
            assertEquals(vista.informe.alta(), cliente.datosCreacion.alta());
        }
    }

    @Nested
    @DisplayName("Valores límite")
    class ValoresLimite {

        @Test
        @DisplayName("CC-E04: conserva valores opcionales nulos y vacíos al mapear")
        void conservaOpcionales() {
            Informe base = informeValido().conAntecedentes(null, "");
            vista.informe = base;
            cliente.resultadoCreacion = new ResultadoCreacionInforme(true, "", null);

            controlador.crearInforme();

            assertNull(cliente.datosCreacion.antecedentes());
            assertEquals("", cliente.datosCreacion.historialEspecialidad());
        }
    }

    @Nested
    @DisplayName("Conjetura de errores")
    class ConjeturaErrores {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CC-A02: no consulta si DNI o especialidad son nulos, vacíos o blancos")
        @CsvFileSource(resources = "/cdu16/controlador-cliente-antecedentes-invalidos.csv",
                numLinesToSkip = 1, encoding = "UTF-8")
        void rechazaEntradaAntecedentes(String caso, String dni, String especialidad) {
            controlador.consultarAntecedentes(textoEntrada(dni), textoEntrada(especialidad));

            assertEquals(0, cliente.llamadasAntecedentes);
            assertFalse(vista.habilitados);
            assertEquals("DNI del paciente y especialidad son obligatorios.", vista.error);
        }

        @Test
        @DisplayName("CC-E04: muestra el error de comunicación")
        void comunicaFalloCliente() {
            cliente.falloCrear = new ErrorComunicacionException("sin conexión", null);

            controlador.crearInforme();

            assertEquals("No se pudo conectar con el servidor.", vista.error);
            assertFalse(vista.limpiada);
        }

        @Test
        @DisplayName("CA-E04: muestra el mensaje de error al consultar antecedentes")
        void comunicaFalloAntecedentes() {
            cliente.falloAntecedentes = new ErrorComunicacionException("sin conexión", null);

            controlador.consultarAntecedentes("87654321B", "Radiologia");

            assertEquals("sin conexión", vista.error);
            assertFalse(vista.habilitados);
        }

        @Test
        @DisplayName("CA-E04: convierte una entrada inválida del cliente en mensaje")
        void argumentoInvalidoDelCliente() {
            cliente.falloAntecedentes =
                    new IllegalArgumentException("parámetros inválidos");

            controlador.consultarAntecedentes("87654321B", "Radiologia");

            assertEquals("parámetros inválidos", vista.error);
            assertFalse(vista.habilitados);
        }

        @Test
        @DisplayName("CC-E05: resultado nulo de creación no se convierte en éxito")
        void resultadoCreacionNulo() {
            cliente.resultadoCreacion = null;
            assertThrows(NullPointerException.class, controlador::crearInforme);
        }

        @Test
        @DisplayName("CA-E05: resultado nulo de antecedentes no se convierte en éxito")
        void resultadoAntecedentesNulo() {
            cliente.resultadoAntecedentes = null;
            assertThrows(NullPointerException.class,
                    () -> controlador.consultarAntecedentes("87654321B", "Radiologia"));
        }
    }

    private static String valor(String validez, String valido) {
        return "V".equals(validez) ? valido : " ";
    }

    private static String texto(String valor) {
        return "NULL".equals(valor) ? null : valor;
    }

    private static String textoEntrada(String valor) {
        return switch (valor) {
            case "NULL" -> null;
            case "EMPTY" -> "";
            case "SPACE" -> " ";
            case "VALID" -> "87654321B";
            case "SPECIALTY" -> "Radiologia";
            default -> throw new IllegalArgumentException("Valor desconocido: " + valor);
        };
    }

    private static Informe informeValido() {
        return new Informe("12345678A", "87654321B", "Radiologia", "Motivo",
                "Consulta", "Diagnostico", "Pruebas", "Tratamiento",
                false, LocalDate.of(2025, 3, 1), "Anamnesis")
                .conAntecedentes("Antecedentes", "Historial");
    }

    private static final class VistaFalsa implements VistaCrearInforme {
        private Informe informe;
        private String exito;
        private String error;
        private boolean limpiada;
        private boolean habilitados;
        private String antecedentes;
        private String historial;

        @Override
        public Informe obtenerInforme() {
            return informe;
        }

        @Override
        public String obtenerDniPaciente() {
            return "";
        }

        @Override
        public String obtenerEspecialidad() {
            return "";
        }

        @Override
        public void cargarAntecedentes(String antecedentes, String historialEspecialidad) {
            this.antecedentes = antecedentes;
            this.historial = historialEspecialidad;
        }

        @Override
        public void habilitarCamposInforme(boolean habilitado) {
            habilitados = habilitado;
        }

        @Override
        public void mostrarExito(String mensaje) {
            exito = mensaje;
        }

        @Override
        public void mostrarError(String mensaje) {
            error = mensaje;
        }

        @Override
        public void limpiar() {
            limpiada = true;
        }
    }

    private static final class ClienteFalso implements ClienteInformes {
        private ResultadoCreacionInforme resultadoCreacion =
                new ResultadoCreacionInforme(false, "rechazado", null);
        private ResultadoAntecedentes resultadoAntecedentes =
                new ResultadoAntecedentes(false, "rechazado", null, null);
        private RuntimeException falloCrear;
        private RuntimeException falloAntecedentes;
        private int llamadasCrear;
        private int llamadasAntecedentes;
        private DatosCreacionInforme datosCreacion;

        @Override
        public ResultadoCreacionInforme crearInforme(DatosCreacionInforme datos) {
            llamadasCrear++;
            datosCreacion = datos;
            if (falloCrear != null) {
                throw falloCrear;
            }
            return resultadoCreacion;
        }

        @Override
        public ResultadoAntecedentes obtenerAntecedentes(String dniPaciente,
                String especialidad) {
            llamadasAntecedentes++;
            if (falloAntecedentes != null) {
                throw falloAntecedentes;
            }
            return resultadoAntecedentes;
        }

        @Override
        public List<InformeResumen> listarInformes(String dniPaciente) {
            return List.of();
        }

        @Override
        public InformeRespuesta obtenerInforme(long idInforme) {
            return null;
        }
    }
}
