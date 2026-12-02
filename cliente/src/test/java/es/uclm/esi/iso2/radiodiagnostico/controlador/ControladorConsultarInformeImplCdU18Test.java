package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.informe.ClienteInformes;
import es.uclm.esi.iso2.radiodiagnostico.informe.DatosCreacionInforme;
import es.uclm.esi.iso2.radiodiagnostico.informe.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.informe.InformeRespuesta;
import es.uclm.esi.iso2.radiodiagnostico.informe.InformeResumen;
import es.uclm.esi.iso2.radiodiagnostico.informe.ResultadoAntecedentes;
import es.uclm.esi.iso2.radiodiagnostico.informe.ResultadoCreacionInforme;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaConsultarInforme;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

class ControladorConsultarInformeImplCdU18Test {

    private VistaFalsa vista;
    private ClienteFalso cliente;
    private ControladorConsultarInformeImpl controlador;

    @BeforeEach
    void preparar() {
        vista = new VistaFalsa();
        cliente = new ClienteFalso();
        controlador = new ControladorConsultarInformeImpl(vista, cliente);
    }

    @Nested
    @DisplayName("Each use")
    class EachUse {

        @Test
        @DisplayName("CI-EU-01: muestra una lista con informes")
        void muestraLista() {
            InformeResumen resumen = new InformeResumen(1, "Radiologia", null);
            cliente.informes = List.of(resumen);

            controlador.listarInformes();

            assertEquals(List.of(resumen), vista.informes);
            assertNull(vista.mensaje);
            assertEquals("87654321B", cliente.ultimoDni);
        }

        @Test
        @DisplayName("CI-EU-02: informa cuando la lista está vacía")
        void listaVacia() {
            controlador.listarInformes();

            assertEquals(List.of(), vista.informes);
            assertEquals("No hay informes para este paciente.", vista.mensaje);
        }

        @Test
        @DisplayName("CI-EU-03: muestra el detalle seleccionado")
        void muestraDetalle() {
            vista.seleccionado = new InformeResumen(1, "Radiologia", null);
            cliente.detalle = informeValido();

            controlador.obtenerInforme();

            assertEquals(cliente.detalle, vista.informe);
            assertEquals(1, cliente.ultimoId);
        }

        @Test
        @DisplayName("CI-EU-04: informa si el detalle ya no existe")
        void detalleNoDisponible() {
            vista.seleccionado = new InformeResumen(1, "Radiologia", null);

            controlador.obtenerInforme();

            assertEquals("El informe seleccionado ya no está disponible.", vista.error);
        }
    }

    @Nested
    @DisplayName("Valores límite")
    class ValoresLimite {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CI-MC-02/03: DNI inválido no llama al cliente")
        @CsvFileSource(resources = "/cdu18/controlador-cliente-listar.csv",
                numLinesToSkip = 1, encoding = "UTF-8")
        void dniInvalido(String caso, String dni) {
            vista.dni = "NULL".equals(dni) ? null : dni;

            controlador.listarInformes();

            assertEquals("El DNI del paciente es obligatorio.", vista.error);
            assertEquals(0, cliente.listados);
        }
    }

    @Nested
    @DisplayName("Conjetura de errores")
    class ConjeturaErrores {

        @Test
        @DisplayName("CI-CJ-01: ausencia de selección no llama al cliente")
        void sinSeleccion() {
            controlador.obtenerInforme();

            assertEquals("Seleccione un informe.", vista.error);
            assertEquals(0, cliente.detalles);
        }

        @Test
        @DisplayName("CI-CJ-02: muestra errores del cliente")
        void errorDelCliente() {
            cliente.error = new ErrorComunicacionException("Sin conexión", null);

            controlador.listarInformes();

            assertEquals("Sin conexión", vista.error);
        }
    }

    private static InformeRespuesta informeValido() {
        return new InformeRespuesta(1, "12345678A", "87654321B",
                "Radiologia", "Motivo", "A", "H", "Consulta",
                "Diagnostico", "", "", false, LocalDate.of(2026, 11, 23), "");
    }

    private static final class VistaFalsa implements VistaConsultarInforme {
        private String dni = "87654321B";
        private InformeResumen seleccionado;
        private List<InformeResumen> informes = List.of();
        private InformeRespuesta informe;
        private String mensaje;
        private String error;

        @Override
        public String obtenerDniPaciente() {
            return dni;
        }

        @Override
        public InformeResumen obtenerInformeSeleccionado() {
            return seleccionado;
        }

        @Override
        public void mostrarInformes(List<InformeResumen> informes) {
            this.informes = informes;
        }

        @Override
        public void mostrarInforme(InformeRespuesta informe) {
            this.informe = informe;
        }

        @Override
        public void mostrarMensaje(String mensaje) {
            this.mensaje = mensaje;
        }

        @Override
        public void mostrarError(String mensaje) {
            error = mensaje;
        }
    }

    private static final class ClienteFalso implements ClienteInformes {
        private List<InformeResumen> informes = List.of();
        private InformeRespuesta detalle;
        private RuntimeException error;
        private int listados;
        private int detalles;
        private String ultimoDni;
        private long ultimoId;

        @Override
        public List<InformeResumen> listarInformes(String dniPaciente) {
            listados++;
            ultimoDni = dniPaciente;
            if (error != null) {
                throw error;
            }
            return informes;
        }

        @Override
        public InformeRespuesta obtenerInforme(long idInforme) {
            detalles++;
            ultimoId = idInforme;
            if (error != null) {
                throw error;
            }
            return detalle;
        }

        @Override
        public ResultadoCreacionInforme crearInforme(DatosCreacionInforme datos) {
            throw new UnsupportedOperationException();
        }

        @Override
        public ResultadoAntecedentes obtenerAntecedentes(
                String dniPaciente, String especialidad) {
            throw new UnsupportedOperationException();
        }
    }
}
