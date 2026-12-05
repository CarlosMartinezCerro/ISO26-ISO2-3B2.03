package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.paciente.DatosPaciente;
import java.time.LocalDate;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU24 · VentanaBajaPaciente")
class VentanaBajaPacienteCdU24Test {

    private static final DatosPaciente PACIENTE =
            new DatosPaciente("12345678Z", "Ana", "Pérez Ruiz",
                    LocalDate.of(1985, 3, 2), "600000000");

    private VentanaBajaPaciente ventana;

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @BeforeEach
    void crearVentana() throws Exception {
        ventana = enHiloFx(VentanaBajaPaciente::new);
    }

    @Nested
    @DisplayName("WV · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("WV-EU-01 a WV-EU-02 · obtener DNI")
        @CsvFileSource(resources = "/cdu24/ventana-baja-dni.csv", numLinesToSkip = 1)
        void obtenerDni(String id, String codigo, String esperado) throws Exception {
            String actual = enHiloFx(() -> {
                campo("#campoDniBaja").setText(switch (codigo) {
                    case "VACIO" -> "";
                    case "BLANCO" -> "   ";
                    case "NORMAL" -> "12345678Z";
                    case "ESPACIOS" -> " 12345678Z ";
                    default -> throw new IllegalArgumentException(codigo);
                });
                return ventana.obtenerDni();
            });

            assertEquals(esperado.equals("NULL") ? null : esperado, actual, id);
        }

        @Test
        @DisplayName("WV-EU-03 · muestra paciente en modo de solo lectura")
        void mostrarPaciente() throws Exception {
            enHiloFx(() -> {
                ventana.mostrarPaciente(PACIENTE);
                return null;
            });

            assertEquals("12345678Z", texto("#campoDniPacienteBaja"));
            assertEquals("Ana", texto("#campoNombrePacienteBaja"));
            assertEquals("Pérez Ruiz", texto("#campoApellidosPacienteBaja"));
            assertEquals("02/03/1985", texto("#campoFechaPacienteBaja"));
            assertEquals("600000000", texto("#campoTelefonoPacienteBaja"));
            assertTrue(deshabilitado("#botonDarDeBaja") == false);
            assertFalse(editable("#campoDniPacienteBaja"));
            assertFalse(editable("#campoNombrePacienteBaja"));
            assertFalse(editable("#campoApellidosPacienteBaja"));
            assertFalse(editable("#campoFechaPacienteBaja"));
            assertFalse(editable("#campoTelefonoPacienteBaja"));
        }

        @Test
        @DisplayName("WV-EU-04 · fecha y teléfono nulos se muestran vacíos")
        void nulosComoCamposVacios() throws Exception {
            DatosPaciente sinOpcionales =
                    new DatosPaciente("12345678Z", "Ana", "Pérez Ruiz", null, null);

            enHiloFx(() -> {
                ventana.mostrarPaciente(sinOpcionales);
                return null;
            });

            assertEquals("", texto("#campoFechaPacienteBaja"));
            assertEquals("", texto("#campoTelefonoPacienteBaja"));
        }

        @Test
        @DisplayName("WV-EU-05 a WV-EU-06 · limpiar paciente y formulario")
        void limpiar() throws Exception {
            enHiloFx(() -> {
                campo("#campoDniBaja").setText("12345678Z");
                ventana.mostrarPaciente(PACIENTE);
                ventana.limpiarPaciente();
                return null;
            });

            assertEquals("", texto("#campoDniPacienteBaja"));
            assertEquals("", texto("#campoNombrePacienteBaja"));
            assertTrue(deshabilitado("#botonDarDeBaja"));

            enHiloFx(() -> {
                campo("#campoDniBaja").setText("12345678Z");
                ventana.mostrarPaciente(PACIENTE);
                ventana.limpiar();
                return null;
            });

            assertEquals("", texto("#campoDniBaja"));
            assertEquals("", texto("#campoDniPacienteBaja"));
            assertTrue(deshabilitado("#botonDarDeBaja"));
        }

        @Test
        @DisplayName("WV-EU-07 · controles deshabilitados durante envío")
        void estadoEnviando() throws Exception {
            enHiloFx(() -> {
                ventana.mostrarPaciente(PACIENTE);
                ventana.establecerEnviando(true);
                return null;
            });

            assertTrue(deshabilitado("#campoDniBaja"));
            assertTrue(deshabilitado("#botonBuscarPacienteBaja"));
            assertTrue(deshabilitado("#botonDarDeBaja"));

            enHiloFx(() -> {
                ventana.establecerEnviando(false);
                return null;
            });

            assertFalse(deshabilitado("#campoDniBaja"));
            assertFalse(deshabilitado("#botonDarDeBaja"));
        }

        @Test
        @DisplayName("WV-EU-08 · callbacks de búsqueda y baja")
        void callbacks() throws Exception {
            AtomicInteger busquedas = new AtomicInteger();
            AtomicInteger bajas = new AtomicInteger();
            enHiloFx(() -> {
                ventana.alPulsarBuscar(busquedas::incrementAndGet);
                ventana.alPulsarDarDeBaja(bajas::incrementAndGet);
                ventana.mostrarPaciente(PACIENTE);
                ((Button) ventana.lookup("#botonBuscarPacienteBaja")).fire();
                ((Button) ventana.lookup("#botonDarDeBaja")).fire();
                return null;
            });

            assertEquals(1, busquedas.get());
            assertEquals(1, bajas.get());
        }
    }

    @Nested
    @DisplayName("WV · Valores límite y decisiones")
    class ValoresLimite {

        @Test
        @DisplayName("WV-MC-01 · DNI mostrado conserva el botón habilitado")
        void dniSinCambios() throws Exception {
            enHiloFx(() -> {
                campo("#campoDniBaja").setText("12345678Z");
                ventana.mostrarPaciente(PACIENTE);
                campo("#campoDniBaja").setText("12345678Z");
                return null;
            });

            assertFalse(deshabilitado("#botonDarDeBaja"));
        }

        @Test
        @DisplayName("WV-MC-04 · DNI cambiado deshabilita la baja")
        void dniCambiado() throws Exception {
            enHiloFx(() -> {
                campo("#campoDniBaja").setText("12345678Z");
                ventana.mostrarPaciente(PACIENTE);
                campo("#campoDniBaja").setText("87654321X");
                return null;
            });

            assertTrue(deshabilitado("#botonDarDeBaja"));
        }
    }

    @Nested
    @DisplayName("WV · Conjetura de errores")
    class ConjeturaErrores {

        @Test
        @DisplayName("WV-EU-09 · mostrar paciente nulo lanza NullPointerException")
        void pacienteNulo() throws Exception {
            assertThrows(NullPointerException.class,
                    () -> enHiloFx(() -> {
                        ventana.mostrarPaciente(null);
                        return null;
                    }));
        }
    }

    private String texto(String id) throws Exception {
        return enHiloFx(() -> campo(id).getText());
    }

    private boolean deshabilitado(String id) throws Exception {
        return enHiloFx(() -> ventana.lookup(id).isDisabled());
    }

    private boolean editable(String id) throws Exception {
        return enHiloFx(() -> campo(id).isEditable());
    }

    private TextField campo(String id) {
        return (TextField) ventana.lookup(id);
    }

    private static <T> T enHiloFx(Supplier<T> accion) throws Exception {
        CompletableFuture<T> resultado = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                resultado.complete(accion.get());
            } catch (RuntimeException | AssertionError error) {
                resultado.completeExceptionally(error);
            }
        });
        try {
            return resultado.get(10, TimeUnit.SECONDS);
        } catch (ExecutionException error) {
            if (error.getCause() instanceof RuntimeException runtime) {
                throw runtime;
            }
            if (error.getCause() instanceof Error fallo) {
                throw fallo;
            }
            throw error;
        }
    }
}
