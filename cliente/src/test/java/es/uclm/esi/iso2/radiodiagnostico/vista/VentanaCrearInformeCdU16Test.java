package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.informe.Informe;
import java.time.LocalDate;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

class VentanaCrearInformeCdU16Test {

    private VentanaCrearInforme ventana;
    private Stage escenario;

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @BeforeEach
    void prepararVentana() throws Exception {
        enHiloFx(() -> {
            ventana = new VentanaCrearInforme();
            escenario = new Stage();
            escenario.setScene(new Scene(ventana, 800, 600));
            escenario.show();
            return null;
        });
    }

    @AfterEach
    void cerrarVentana() throws Exception {
        if (escenario != null) {
            enHiloFx(() -> {
                escenario.close();
                return null;
            });
        }
    }

    @Nested
    @DisplayName("Each use")
    class EachUse {

        @Test
        @DisplayName("VF-E01: construye el informe con los campos y valores recortados")
        void obtieneInformeValido() throws Exception {
            Informe resultado = formularioValido("01/03/2025");

            assertEquals("87654321B", resultado.dniPaciente());
            assertEquals("Radiologia", resultado.especialidad());
            assertEquals("Consulta", resultado.consultaActual());
            assertEquals("Diagnostico", resultado.diagnostico());
            assertEquals(LocalDate.of(2025, 3, 1), resultado.fecha());
            assertFalse(resultado.alta());
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("VF-E06: carga antecedentes o normaliza null a vacío")
        @CsvFileSource(resources = "/cdu16/ventana-antecedentes.csv",
                numLinesToSkip = 1, encoding = "UTF-8")
        void cargaAntecedentes(String caso, String antecedentes, String historial)
                throws Exception {
            enHiloFx(() -> {
                ventana.cargarAntecedentes(texto(antecedentes), texto(historial));
                return null;
            });

            assertEquals(texto(antecedentes) == null ? "" : texto(antecedentes),
                    enHiloFx(() -> area("#campoAntecedentes").getText()));
            assertEquals(texto(historial) == null ? "" : texto(historial),
                    enHiloFx(() -> area("#campoHistorialEspecialidad").getText()));
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("VF-E04: los getters recortan DNI y especialidad")
        @CsvFileSource(resources = "/cdu16/ventana-getters.csv",
                numLinesToSkip = 1, encoding = "UTF-8")
        void gettersRecortanTexto(String caso, String valor, String esperado)
                throws Exception {
            enHiloFx(() -> {
                campo("#campoDniPaciente").setText(valor);
                campo("#campoEspecialidad").setText(valor);
                return null;
            });

            assertEquals(esperado, enHiloFx(() -> ventana.obtenerDniPaciente()));
            assertEquals(esperado, enHiloFx(() -> ventana.obtenerEspecialidad()));
        }

        @Test
        @DisplayName("VF-E03: conserva campos opcionales recortados")
        void conservaCamposOpcionales() throws Exception {
            enHiloFx(() -> {
                escribirObligatorios();
                campo("#campoMotivoConsulta").setText("  Dolor  ");
                area("#campoPruebas").setText("  Resonancia  ");
                datePicker().getEditor().setText("01/03/2025");
                return null;
            });

            Informe resultado = enHiloFx(() -> ventana.obtenerInforme());

            assertEquals("Dolor", resultado.motivoConsulta());
            assertEquals("Resonancia", resultado.pruebas());
            assertEquals("", resultado.tratamiento());
        }

        @Test
        @DisplayName("VF-E05: cargar antecedentes no altera los textos recibidos")
        void conservaTextosAntecedentes() throws Exception {
            enHiloFx(() -> {
                ventana.cargarAntecedentes(" Antecedente ", " Historial ");
                return null;
            });

            assertEquals(" Antecedente ",
                    enHiloFx(() -> area("#campoAntecedentes").getText()));
            assertEquals(" Historial ",
                    enHiloFx(() -> area("#campoHistorialEspecialidad").getText()));
        }
    }

    @Nested
    @DisplayName("Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VF-PW: combina los campos requeridos del formulario")
        @CsvFileSource(resources = "/cdu16/ventana-pairwise.csv",
                numLinesToSkip = 1, encoding = "UTF-8")
        void camposPairwise(String caso, String dni, String especialidad,
                String consulta, String diagnostico, String fecha) throws Exception {
            enHiloFx(() -> {
                campo("#campoDniPaciente").setText(valor(dni, "87654321B"));
                campo("#campoEspecialidad").setText(valor(especialidad, "Radiologia"));
                area("#campoConsultaActual").setText(valor(consulta, "Consulta"));
                area("#campoDiagnostico").setText(valor(diagnostico, "Diagnostico"));
                datePicker().getEditor().setText("V".equals(fecha)
                        ? "01/03/2025" : "");
                return null;
            });

            Informe resultado = enHiloFx(() -> ventana.obtenerInforme());

            if ("VF-PW01".equals(caso)) {
                assertEquals("87654321B", resultado.dniPaciente());
            } else {
                assertNull(resultado);
            }
        }
    }

    @Nested
    @DisplayName("Valores límite")
    class ValoresLimite {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VF-E02: convierte las fechas admitidas por el conversor")
        @CsvFileSource(resources = "/cdu16/ventana-fechas.csv",
                numLinesToSkip = 1, encoding = "UTF-8")
        void interpretaFecha(String caso, String texto, String esperado) throws Exception {
            enHiloFx(() -> {
                escribirObligatorios();
                datePicker().getEditor().setText(texto);
                return null;
            });

            Informe resultado = enHiloFx(() -> ventana.obtenerInforme());

            if ("NULL".equals(esperado)) {
                assertNull(resultado);
            } else {
                assertEquals(LocalDate.parse(esperado), resultado.fecha());
            }
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("VF-MC/DC: cada obligatorio ausente impide construir el informe")
        @CsvFileSource(resources = "/cdu16/ventana-obligatorios.csv",
                numLinesToSkip = 1, encoding = "UTF-8")
        void obligatorioAusente(String caso, String campo) throws Exception {
            enHiloFx(() -> {
                escribirObligatorios();
                switch (campo) {
                    case "dniPaciente", "especialidad" ->
                        campo("#campo" + (campo.equals("dniPaciente")
                                ? "DniPaciente" : "Especialidad")).setText(" ");
                    case "consultaActual" -> area("#campoConsultaActual").setText(" ");
                    case "diagnostico" -> area("#campoDiagnostico").setText(" ");
                    case "fecha" -> datePicker().getEditor().setText("");
                    default -> throw new IllegalArgumentException("Campo: " + campo);
                }
                return null;
            });

            assertNull(enHiloFx(() -> ventana.obtenerInforme()));
        }
    }

    @Nested
    @DisplayName("Conjetura de errores")
    class ConjeturaErrores {

        @Test
        @DisplayName("VF-E07: una fecha vacía no permite crear el informe")
        void rechazaFechaVacia() throws Exception {
            enHiloFx(() -> {
                escribirObligatorios();
                datePicker().getEditor().setText("");
                return null;
            });

            assertNull(enHiloFx(() -> ventana.obtenerInforme()));
        }

        @Test
        @DisplayName("Limpieza tras crear restaura los campos y deshabilita la creación")
        void limpiarFormulario() throws Exception {
            enHiloFx(() -> {
                escribirObligatorios();
                campo("#campoEspecialidad").setText("Radiologia");
                ventana.habilitarCamposInforme(true);
                ventana.limpiar();
                return null;
            });

            assertEquals("", enHiloFx(() -> campo("#campoEspecialidad").getText()));
            assertEquals("", enHiloFx(() -> area("#campoDiagnostico").getText()));
            assertEquals(LocalDate.now(), enHiloFx(() -> datePicker().getValue()));
            assertTrue(enHiloFx(() -> boton("#botonCrearInforme").isDisabled()));
        }

        @Test
        @DisplayName("Los botones ejecutan las acciones registradas")
        void registraAccionesDeLosBotones() throws Exception {
            AtomicBoolean crearEjecutado = new AtomicBoolean();
            AtomicBoolean cargarEjecutado = new AtomicBoolean();
            enHiloFx(() -> {
                ventana.habilitarCamposInforme(true);
                ventana.alPulsarCrear(() -> crearEjecutado.set(true));
                ventana.alPulsarCargarAntecedentes(() -> cargarEjecutado.set(true));
                boton("#botonCrearInforme").fire();
                boton("#botonCargarAntecedentes").fire();
                return null;
            });

            assertTrue(crearEjecutado.get());
            assertTrue(cargarEjecutado.get());
        }
    }

    private Informe formularioValido(String fecha) throws Exception {
        enHiloFx(() -> {
            escribirObligatorios();
            datePicker().getEditor().setText(fecha);
            return null;
        });
        return enHiloFx(() -> ventana.obtenerInforme());
    }

    private void escribirObligatorios() {
        campo("#campoDniPaciente").setText(" 87654321B ");
        campo("#campoEspecialidad").setText(" Radiologia ");
        area("#campoConsultaActual").setText(" Consulta ");
        area("#campoDiagnostico").setText(" Diagnostico ");
    }

    private TextField campo(String id) {
        return (TextField) ventana.lookup(id);
    }

    private TextArea area(String id) {
        return (TextArea) ventana.lookup(id);
    }

    private DatePicker datePicker() {
        return (DatePicker) ventana.lookup("#campoFecha");
    }

    private Button boton(String id) {
        return (Button) ventana.lookup(id);
    }

    private static String valor(String validez, String valido) {
        return "V".equals(validez) ? valido : " ";
    }

    private static String texto(String valor) {
        return "NULL".equals(valor) ? null : valor;
    }

    private static <T> T enHiloFx(Supplier<T> accion) throws Exception {
        CompletableFuture<T> resultado = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                resultado.complete(accion.get());
            } catch (RuntimeException | AssertionError excepcion) {
                resultado.completeExceptionally(excepcion);
            }
        });
        return resultado.get(10, TimeUnit.SECONDS);
    }
}
