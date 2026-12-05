package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.ListCell;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU7, unidad VT de {@link VentanaNotificarInforme}: lo que lee del formulario, cómo muestra el resultado y
 * el botón. Diseño: docs/testing/CdU7-diseno-pruebas.md.
 */
@DisplayName("CdU7 · VentanaNotificarInforme")
@SuppressWarnings("unchecked")
class VentanaNotificarInformeCdU7Test {

    private VentanaNotificarInforme ventana;

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @BeforeEach
    void crearVentana() throws Exception {
        ventana = enHiloFx(VentanaNotificarInforme::new);
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("VT-EU-01 a VT-EU-05: número de informe escrito")
    @CsvSource(delimiter = '|', nullValues = "NULL", value = {
            "VT-EU-01 | 7 | 7",
            "VT-EU-02 | '  7  ' | 7",
            "VT-EU-03 | '' | ''",
            "VT-EU-04 | '   ' | ''",
            "VT-EU-05 | NULL | ''"})
    void informe(String id, String escrito, String leido) throws Exception {
        assertEquals(leido, enHiloFx(() -> {
            ((TextField) ventana.lookup("#campoInforme")).setText(escrito);
            return ventana.obtenerIdInforme();
        }), id);
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("VT-EU-06 a VT-EU-07: canal elegido")
    @CsvSource({"VT-EU-06, SMS", "VT-EU-07, APLICACION"})
    void canal(String id, String canal) throws Exception {
        assertEquals(canal, enHiloFx(() -> {
            ((ComboBox<String>) ventana.lookup("#comboCanal")).setValue(canal);
            return ventana.obtenerCanal();
        }), id);
    }

    @Test
    @DisplayName("VT-EU-08: sin canal elegido")
    void sinCanal() throws Exception {
        assertNull(enHiloFx(ventana::obtenerCanal));
    }

    @Test
    @DisplayName("VT-EU-09: los canales son los del CdU5")
    void canales() throws Exception {
        assertEquals(VentanaNotificar.CANALES,
                enHiloFx(() -> ((ComboBox<String>) ventana.lookup("#comboCanal")).getItems()));
    }

    @Test
    @DisplayName("VT-EU-10: éxito en verde")
    void exito() throws Exception {
        Label estado = enHiloFx(() -> {
            ventana.mostrarExito("Avisado");
            return (Label) ventana.lookup("#etiquetaEstado");
        });
        assertEquals("Avisado", estado.getText());
        assertEquals(VentanaNotificarInforme.ESTILO_EXITO, estado.getStyle());
    }

    @Test
    @DisplayName("VT-EU-11: error en rojo, y un éxito posterior lo sustituye")
    void error() throws Exception {
        Label estado = enHiloFx(() -> {
            ventana.mostrarError("Fallo");
            return (Label) ventana.lookup("#etiquetaEstado");
        });
        assertEquals("Fallo", estado.getText());
        assertEquals(VentanaNotificarInforme.ESTILO_ERROR, estado.getStyle());
        enHiloFx(() -> {
            ventana.mostrarExito("Avisado");
            return null;
        });
        assertEquals(VentanaNotificarInforme.ESTILO_EXITO, estado.getStyle());
    }

    @Test
    @DisplayName("VT-EU-12: limpiar vacía el informe y conserva el canal")
    void limpiar() throws Exception {
        String[] resultado = enHiloFx(() -> {
            ((TextField) ventana.lookup("#campoInforme")).setText("7");
            ((ComboBox<String>) ventana.lookup("#comboCanal")).setValue("SMS");
            ventana.limpiar();
            return new String[] {ventana.obtenerIdInforme(), ventana.obtenerCanal()};
        });
        assertEquals("", resultado[0]);
        assertEquals("SMS", resultado[1]);
    }

    @Test
    @DisplayName("VT-EU-13: el botón ejecuta la acción del controlador una vez")
    void boton() throws Exception {
        AtomicInteger pulsaciones = new AtomicInteger();
        enHiloFx(() -> {
            ventana.alPulsarNotificar(pulsaciones::incrementAndGet);
            ((Button) ventana.lookup("#botonNotificar")).fire();
            return null;
        });
        assertEquals(1, pulsaciones.get());
    }

    @Test
    @DisplayName("VT-EU-14: sin acción conectada el botón no falla")
    void botonSinAccion() throws Exception {
        assertTrue(enHiloFx(() -> {
            ((Button) ventana.lookup("#botonNotificar")).fire();
            return true;
        }));
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("VT-EU-16 a VT-EU-18: el desplegable muestra el canal con su descripción")
    @CsvSource(delimiter = '|', nullValues = "NULL", value = {
            "VT-EU-16 | SMS", "VT-EU-17 | APLICACION", "VT-EU-18 = sin canal: el texto de ayuda | NULL"})
    void celdaCanal(String id, String canal) throws Exception {
        String mostrado = enHiloFx(() -> {
            ComboBox<String> combo = (ComboBox<String>) ventana.lookup("#comboCanal");
            new Scene(ventana);
            combo.setValue(canal);
            ventana.applyCss();
            ventana.layout();
            ListCell<String> celda = combo.getButtonCell();
            return celda.getText();
        });
        assertEquals(canal == null ? "Elija canal" : VentanaNotificar.descripcion(canal), mostrado, id);
    }

    @Test
    @DisplayName("VT-EU-15: título del CdU7")
    void titulo() {
        assertTrue(VentanaNotificarInforme.TITULO.contains("CdU7"));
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
