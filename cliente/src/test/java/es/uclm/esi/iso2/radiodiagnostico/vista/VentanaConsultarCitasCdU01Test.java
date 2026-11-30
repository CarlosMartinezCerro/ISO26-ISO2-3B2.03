package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaPaciente;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU01 · VentanaConsultarCitas")
class VentanaConsultarCitasCdU01Test {

    private VentanaConsultarCitas ventana;
    private Stage escenario;

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @BeforeEach
    void prepararVentana() throws Exception {
        enHiloFx(() -> {
            ventana = new VentanaConsultarCitas();
            escenario = new Stage();
            escenario.setScene(new Scene(ventana, 800, 600));
            escenario.show();
            return null;
        });
    }

    @AfterEach
    void cerrarVentana() throws Exception {
        enHiloFx(() -> {
            if (escenario != null) {
                escenario.close();
            }
            return null;
        });
    }

    @Nested
    @DisplayName("Each use")
    class EachUse {
        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu01/va-each-use.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("VA-EU · muestra la cardinalidad y los datos recibidos")
        @SuppressWarnings("unchecked")
        void muestraLasCitas(String id, int numeroCitas) throws Exception {
            enHiloFx(() -> {
                List<CitaPaciente> citas = new ArrayList<>();
                for (int i = 1; i <= numeroCitas; i++) {
                    citas.add(new CitaPaciente("CITA-" + i, "SOL-" + i, "12345678Z",
                            "Radiografía", LocalDateTime.of(2026, 12, i, 10, 30),
                            "SALA-" + i, "ASIGNADA"));
                }

                ventana.mostrarCitas(citas);
                TableView<CitaPaciente> tabla = (TableView<CitaPaciente>) ventana.lookup(".table-view");
                assertEquals(numeroCitas, tabla.getItems().size());
                assertEquals(List.of("ID", "Tipo de prueba", "Fecha y hora", "Sala", "Estado"),
                        tabla.getColumns().stream().map(TableColumn::getText).toList());
                if (numeroCitas > 0) {
                    CitaPaciente primera = citas.get(0);
                    assertEquals("CITA-1", valor(tabla, 0, primera));
                    assertEquals("Radiografía", valor(tabla, 1, primera));
                    assertEquals("01/12/2026 10:30", valor(tabla, 2, primera));
                    assertEquals("SALA-1", valor(tabla, 3, primera));
                    assertEquals("ASIGNADA", valor(tabla, 4, primera));
                }
                return null;
            });
        }

        @Test
        @DisplayName("VB-EU-01 · el botón ejecuta una vez la acción registrada")
        void botonInvocaLaAccion() throws Exception {
            AtomicInteger llamadas = new AtomicInteger();
            enHiloFx(() -> {
                ventana.alPulsarConsultar(llamadas::incrementAndGet);
                ((Button) ventana.lookup("#botonConsultarCitas")).fire();
                return null;
            });
            assertEquals(1, llamadas.get());
        }
    }

    @SuppressWarnings("unchecked")
    private static String valor(TableView<CitaPaciente> tabla, int columna, CitaPaciente cita) {
        return (String) tabla.getColumns().get(columna).getCellObservableValue(cita).getValue();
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
        return resultado.get(10, TimeUnit.SECONDS);
    }
}
