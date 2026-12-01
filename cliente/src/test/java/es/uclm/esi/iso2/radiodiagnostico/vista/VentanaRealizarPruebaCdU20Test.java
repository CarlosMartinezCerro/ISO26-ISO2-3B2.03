package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaPaciente;
import java.time.LocalDateTime;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.control.Button;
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
        @DisplayName("VW-EU-04 · los getters devuelven cita e incidencias opcionales")
        void obtieneDatosDelFormulario() throws Exception {
            String[] datos = enHiloFx(() -> {
                ((TextField) ventana.lookup("#campoIdCita")).setText(" cita-1 ");
                ((TextArea) ventana.lookup("#campoIncidencias")).setText(" Retraso ");
                return new String[]{ventana.obtenerIdCita(), ventana.obtenerIncidencias()};
            });
            assertEquals(" cita-1 ", datos[0]);
            assertEquals("Retraso", datos[1]);
        }

        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu20/ventana-estados.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("VW-EU · muestra la cita y deshabilita duplicados de citas realizadas")
        void muestraEstadoYControlaElRegistro(String id, String estado, boolean deshabilitado) throws Exception {
            enHiloFx(() -> {
                ventana.mostrarCita(new CitaPaciente("cita-1", "sol-1", "12345678A", "RM",
                        LocalDateTime.of(2026, 11, 30, 10, 0), "Sala 1", estado));
                assertEquals(deshabilitado,
                        ((Button) ventana.lookup("#botonRegistrarRealizacion")).isDisabled());
                return null;
            });
        }

        @Test
        @DisplayName("VW-EU-05 · los botones ejecutan las acciones conectadas")
        void botonesInvocanAcciones() throws Exception {
            AtomicBoolean busqueda = new AtomicBoolean();
            AtomicBoolean registro = new AtomicBoolean();
            enHiloFx(() -> {
                ventana.mostrarCita(new CitaPaciente("cita-1", "sol-1", "12345678A", "RM",
                        LocalDateTime.of(2026, 11, 30, 10, 0), "Sala 1", "ASIGNADA"));
                ventana.alPulsarBuscar(() -> busqueda.set(true));
                ventana.alPulsarRegistrar(() -> registro.set(true));
                ((Button) ventana.lookup("#botonBuscarCita")).fire();
                ((Button) ventana.lookup("#botonRegistrarRealizacion")).fire();
                return null;
            });
            assertTrue(busqueda.get());
            assertTrue(registro.get());
        }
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
