package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.informe.InformeRespuesta;
import es.uclm.esi.iso2.radiodiagnostico.informe.InformeResumen;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class VentanaConsultarInformeCdU18Test {

    private VentanaConsultarInforme ventana;
    private Stage escenario;

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @BeforeEach
    void preparar() throws Exception {
        enHiloFx(() -> {
            ventana = new VentanaConsultarInforme();
            escenario = new Stage();
            escenario.setScene(new Scene(ventana, 800, 600));
            escenario.show();
            return null;
        });
    }

    @AfterEach
    void cerrar() throws Exception {
        enHiloFx(() -> {
            escenario.close();
            return null;
        });
    }

    @Nested
    @DisplayName("Each use")
    class EachUse {

        @Test
        @DisplayName("VI-EU-01: muestra lista vacía y fechas")
        void muestraInformes() throws Exception {
            enHiloFx(() -> {
                ventana.mostrarInformes(List.of());
                assertTrue(tabla().getItems().isEmpty());

                InformeResumen resumen = new InformeResumen(
                        1, "Radiologia", LocalDate.of(2026, 11, 23));
                ventana.mostrarInformes(List.of(resumen));
                assertEquals("23/11/2026", tabla().getColumns().get(2)
                        .getCellObservableValue(resumen).getValue());
                return null;
            });
        }

        @Test
        @DisplayName("VI-EU-02: muestra detalle completo y valores nulos")
        void muestraDetalle() throws Exception {
            enHiloFx(() -> {
                ventana.mostrarInforme(new InformeRespuesta(1, null, null, null,
                        null, null, null, null, null, null, null, false, null, null));
                assertFalse(tabla().isVisible());
                VBox detalle = (VBox) ventana.lookup("#detalleInforme");
                assertTrue(detalle.getChildren().stream()
                        .filter(TextArea.class::isInstance)
                        .map(TextArea.class::cast)
                        .allMatch(campo -> campo.getText().isEmpty()));
                return null;
            });
        }
    }

    @Nested
    @DisplayName("Conjetura de errores")
    class ConjeturaErrores {

        @Test
        @DisplayName("VI-CJ-01: la acción de listar solo se ejecuta registrada")
        void accionListar() throws Exception {
            AtomicInteger llamadas = new AtomicInteger();
            enHiloFx(() -> {
                ((Button) ventana.lookup("#botonListarInformes")).fire();
                ventana.alPulsarListar(llamadas::incrementAndGet);
                ((Button) ventana.lookup("#botonListarInformes")).fire();
                assertEquals(1, llamadas.get());
                return null;
            });
        }

        @Test
        @DisplayName("VI-CJ-02: volver restaura la tabla")
        void volver() throws Exception {
            enHiloFx(() -> {
                ventana.mostrarInforme(new InformeRespuesta(1, null, null, null,
                        null, null, null, null, null, null, null, false, null, null));
                ((Button) ventana.lookup("#botonVolverInformes")).fire();
                assertTrue(tabla().isVisible());
                return null;
            });
        }
    }

    @SuppressWarnings("unchecked")
    private TableView<InformeResumen> tabla() {
        return (TableView<InformeResumen>) ventana.lookup(".table-view");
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
