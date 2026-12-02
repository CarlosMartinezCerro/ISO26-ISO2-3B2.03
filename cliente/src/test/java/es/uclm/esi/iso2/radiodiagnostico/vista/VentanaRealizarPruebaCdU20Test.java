package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaPaciente;
import java.time.LocalDateTime;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU20 · VentanaRealizarPrueba")
class VentanaRealizarPruebaCdU20Test {
    private VentanaRealizarPrueba ventana;

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @BeforeEach
    void crearVentana() throws Exception {
        ventana = enHiloFx(VentanaRealizarPrueba::new);
    }

    @Nested
    @DisplayName("Each use")
    class EachUse {
        @Test
        @DisplayName("VW-EU-01 · el getter devuelve el identificador escrito")
        void obtieneIdentificador() throws Exception {
            String id = enHiloFx(() -> {
                ((TextField) ventana.lookup("#campoIdCita")).setText(" cita-1 ");
                return ventana.obtenerIdCita();
            });
            assertEquals(" cita-1 ", id);
        }

        @Test
        @DisplayName("VW-EU-02 · incidencias vacías se representan como null")
        void incidenciasVacias() throws Exception {
            String incidencias = enHiloFx(() -> {
                ((TextArea) ventana.lookup("#campoIncidencias")).setText("");
                return ventana.obtenerIncidencias();
            });
            assertNull(incidencias);
        }

        @Test
        @DisplayName("VW-EU-03 · incidencias en blanco se representan como null")
        void incidenciasEnBlanco() throws Exception {
            String incidencias = enHiloFx(() -> {
                ((TextArea) ventana.lookup("#campoIncidencias")).setText("   ");
                return ventana.obtenerIncidencias();
            });
            assertNull(incidencias);
        }

        @Test
        @DisplayName("VW-EU-04 · incidencias con espacios exteriores se recortan")
        void incidenciasConTexto() throws Exception {
            String incidencias = enHiloFx(() -> {
                ((TextArea) ventana.lookup("#campoIncidencias")).setText(" Retraso ");
                return ventana.obtenerIncidencias();
            });
            assertEquals("Retraso", incidencias);
        }

        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu20/ventana-estados.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("VW-EU · muestra datos y habilita según estado")
        void muestraEstadoYCita(String id, String estado, boolean deshabilitado) throws Exception {
            enHiloFx(() -> {
                ventana.mostrarCita(cita(estado));
                assertEquals(deshabilitado,
                        ((Button) ventana.lookup("#botonRegistrarRealizacion")).isDisabled());
                assertTrue(textoDeCita().contains("12345678A"));
                assertTrue(textoDeCita().contains("RM"));
                assertTrue(textoDeCita().contains(estado));
                return null;
            });
        }

        @Test
        @DisplayName("VW-EU-08 · los botones ejecutan sus callbacks")
        void botonesInvocanAcciones() throws Exception {
            AtomicBoolean busqueda = new AtomicBoolean();
            AtomicBoolean registro = new AtomicBoolean();
            enHiloFx(() -> {
                ventana.mostrarCita(cita("ASIGNADA"));
                ventana.alPulsarBuscar(() -> busqueda.set(true));
                ventana.alPulsarRegistrar(() -> registro.set(true));
                ((Button) ventana.lookup("#botonBuscarCita")).fire();
                ((Button) ventana.lookup("#botonRegistrarRealizacion")).fire();
                return null;
            });
            assertTrue(busqueda.get());
            assertTrue(registro.get());
        }

        @Test
        @DisplayName("VW-EU-09 · durante el envío se deshabilitan ambos botones")
        void envioEnCursoDeshabilitaControles() throws Exception {
            enHiloFx(() -> {
                ventana.mostrarCita(cita("ASIGNADA"));
                ventana.setEnvioEnCurso(true);
                assertTrue(((Button) ventana.lookup("#botonBuscarCita")).isDisabled());
                assertTrue(((Button) ventana.lookup("#botonRegistrarRealizacion")).isDisabled());
                ventana.setEnvioEnCurso(false);
                assertFalse(((Button) ventana.lookup("#botonBuscarCita")).isDisabled());
                assertFalse(((Button) ventana.lookup("#botonRegistrarRealizacion")).isDisabled());
                return null;
            });
        }

        @Test
        @DisplayName("VW-EU-10 · una cita realizada sigue sin permitir registro tras el envío")
        void conservaEstadoRealizado() throws Exception {
            enHiloFx(() -> {
                ventana.mostrarCita(cita("REALIZADA"));
                ventana.setEnvioEnCurso(true);
                assertTrue(((Button) ventana.lookup("#botonBuscarCita")).isDisabled());
                assertTrue(((Button) ventana.lookup("#botonRegistrarRealizacion")).isDisabled());
                ventana.setEnvioEnCurso(false);
                assertFalse(((Button) ventana.lookup("#botonBuscarCita")).isDisabled());
                assertTrue(((Button) ventana.lookup("#botonRegistrarRealizacion")).isDisabled());
                return null;
            });
        }

        @Test
        @DisplayName("VW-EU-11 · mostrar éxito actualiza el mensaje visible")
        void muestraExito() throws Exception {
            String mensaje = enHiloFx(() -> {
                ventana.mostrarExito("Registrada");
                return ((Label) ventana.lookup("#mensajeRealizacion")).getText();
            });
            assertEquals("Registrada", mensaje);
        }

        @Test
        @DisplayName("VW-EU-12 · mostrar error actualiza el mensaje visible")
        void muestraError() throws Exception {
            String mensaje = enHiloFx(() -> {
                ventana.mostrarError("Fallo");
                return ((Label) ventana.lookup("#mensajeRealizacion")).getText();
            });
            assertEquals("Fallo", mensaje);
        }
    }

    private String textoDeCita() {
        return ventana.getChildrenUnmodifiable().stream()
                .filter(Label.class::isInstance)
                .map(Label.class::cast)
                .map(Label::getText)
                .filter(texto -> texto.startsWith("Paciente:"))
                .findFirst().orElseThrow();
    }

    private static CitaPaciente cita(String estado) {
        return new CitaPaciente("cita-1", "sol-1", "12345678A", "RM",
                LocalDateTime.of(2026, 11, 30, 10, 0), "Sala 1", estado);
    }

    private static <T> T enHiloFx(Supplier<T> accion) throws Exception {
        CompletableFuture<T> resultado = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                resultado.complete(accion.get());
            } catch (RuntimeException | AssertionError e) {
                resultado.completeExceptionally(e);
            }
        });
        return resultado.get(10, TimeUnit.SECONDS);
    }
}
