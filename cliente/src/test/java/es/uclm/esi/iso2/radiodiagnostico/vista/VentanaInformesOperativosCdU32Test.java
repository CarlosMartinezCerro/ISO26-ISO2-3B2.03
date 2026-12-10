package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.time.LocalDate;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU32, unidad VI ({@link VentanaInformesOperativos}). {@code mostrarError} abre un diálogo que bloquea y no
 * se prueba aquí. Diseño: docs/testing/CdU32-diseno-pruebas.md.
 */
@DisplayName("CdU32 · VentanaInformesOperativos")
class VentanaInformesOperativosCdU32Test {

    private VentanaInformesOperativos ventana;

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @BeforeEach
    void crearVentana() throws Exception {
        ventana = enHiloFx(VentanaInformesOperativos::new);
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("VI-EU-01 a VI-EU-07: lectura de las fechas escritas (dd/mm/aaaa estricto)")
    @CsvSource(delimiter = '|', value = {
            "VI-EU-01 | 01/12/2026 | 2026-12-01",
            "VI-EU-02 | ' 31/12/2026 ' | 2026-12-31",
            "VI-EU-03 | 29/02/2024 | 2024-02-29",
            "VI-EU-04 | 29/02/2026 | ",
            "VI-EU-05 | 2026-12-01 | ",
            "VI-EU-06 | 1/12/2026 | ",
            "VI-EU-07 | '' | "})
    void fechas(String id, String texto, String esperado) throws Exception {
        LocalDate[] leidas = enHiloFx(() -> {
            campo("#campoDesdeInforme").getEditor().setText(texto);
            campo("#campoHastaInforme").getEditor().setText(texto);
            return new LocalDate[] {ventana.obtenerDesde(), ventana.obtenerHasta()};
        });

        LocalDate fecha = esperado == null ? null : LocalDate.parse(esperado);
        assertEquals(fecha, leidas[0], id);
        assertEquals(fecha, leidas[1], id);
    }

    @Test
    @DisplayName("VI-EU-08: mostrarInforme y limpiar")
    void mostrarYLimpiar() throws Exception {
        String[] antes = enHiloFx(() -> {
            ventana.mostrarInforme("texto del informe", "Informe generado.");
            return new String[] {area().getText(), etiqueta().getText()};
        });
        String[] despues = enHiloFx(() -> {
            ventana.limpiar();
            return new String[] {area().getText(), etiqueta().getText()};
        });

        assertEquals("texto del informe", antes[0]);
        assertEquals("Informe generado.", antes[1]);
        assertEquals("", despues[0]);
        assertEquals("", despues[1]);
    }

    @Test
    @DisplayName("VI-EU-09: el informe no se puede editar y el botón llama a su acción")
    void botonYArea() throws Exception {
        AtomicInteger veces = new AtomicInteger();
        boolean editable = enHiloFx(() -> {
            ventana.alPulsarGenerar(veces::incrementAndGet);
            ((Button) ventana.lookup("#botonGenerarInforme")).fire();
            return area().isEditable();
        });

        assertFalse(editable);
        assertEquals(1, veces.get());
    }

    private DatePicker campo(String id) {
        return (DatePicker) ventana.lookup(id);
    }

    private TextArea area() {
        return (TextArea) ventana.lookup("#areaInforme");
    }

    private Label etiqueta() {
        return (Label) ventana.lookup("#etiquetaMensajeInforme");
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
