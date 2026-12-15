package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU9, unidad VT de {@link VentanaResponderEncuesta}: lo que lee del formulario, cómo muestra el resultado,
 * limpiar y el botón. Diseño: docs/testing/CdU9-diseno-pruebas.md.
 */
@DisplayName("CdU9 · VentanaResponderEncuesta")
@SuppressWarnings("unchecked")
class VentanaResponderEncuestaCdU9Test {

    private static final List<String> COMBOS =
            List.of("#comboAtencion", "#comboPuntualidad", "#comboInstalaciones", "#comboInformacion");
    private VentanaResponderEncuesta ventana;

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @BeforeEach
    void crearVentana() throws Exception {
        ventana = enHiloFx(VentanaResponderEncuesta::new);
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("VT-EU-01 a VT-EU-04: cita y DNI escritos")
    @CsvSource(delimiter = '|', nullValues = "NULL", value = {
            "VT-EU-01 | CIT-001 | 12345678Z | CIT-001 | 12345678Z",
            "VT-EU-02 | '  CIT-001 ' | ' 12345678Z  ' | CIT-001 | 12345678Z",
            "VT-EU-03 | '' | '   ' | '' | ''",
            "VT-EU-04 | NULL | NULL | '' | ''"})
    void textos(String id, String cita, String dni, String citaLeida, String dniLeido) throws Exception {
        String[] leido = enHiloFx(() -> {
            ((TextField) ventana.lookup("#campoCita")).setText(cita);
            ((TextField) ventana.lookup("#campoDni")).setText(dni);
            return new String[] {ventana.obtenerIdCita(), ventana.obtenerDniPaciente()};
        });
        assertEquals(citaLeida, leido[0], id);
        assertEquals(dniLeido, leido[1], id);
    }

    @Test
    @DisplayName("VT-EU-05: valoraciones elegidas")
    void valoraciones() throws Exception {
        List<Integer> leidas = enHiloFx(() -> {
            int valor = 1;
            for (String combo : COMBOS) {
                ((ComboBox<Integer>) ventana.lookup(combo)).setValue(valor++);
            }
            return Arrays.asList(ventana.obtenerAtencion(), ventana.obtenerPuntualidad(),
                    ventana.obtenerInstalaciones(), ventana.obtenerInformacion());
        });
        assertEquals(List.of(1, 2, 3, 4), leidas);
    }

    @Test
    @DisplayName("VT-EU-06: sin valoraciones elegidas")
    void sinValoraciones() throws Exception {
        List<Integer> leidas = enHiloFx(() -> Arrays.asList(ventana.obtenerAtencion(), ventana.obtenerPuntualidad(),
                ventana.obtenerInstalaciones(), ventana.obtenerInformacion()));
        assertEquals(Arrays.asList(null, null, null, null), leidas);
    }

    @Test
    @DisplayName("VT-EU-07: los desplegables ofrecen 1 a 5")
    void opciones() throws Exception {
        for (String combo : COMBOS) {
            assertEquals(List.of(1, 2, 3, 4, 5), enHiloFx(() -> List.copyOf(
                    ((ComboBox<Integer>) ventana.lookup(combo)).getItems())), combo);
        }
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("VT-EU-08 a VT-EU-10: comentario tal cual")
    @CsvSource(delimiter = '|', nullValues = "NULL", value = {
            "VT-EU-08 | Muy amables | Muy amables",
            "VT-EU-09 | '  con espacios  ' | '  con espacios  '",
            "VT-EU-10 | NULL | ''"})
    void comentario(String id, String escrito, String leido) throws Exception {
        assertEquals(leido, enHiloFx(() -> {
            ((TextArea) ventana.lookup("#areaComentario")).setText(escrito);
            return ventana.obtenerComentario();
        }), id);
    }

    @Test
    @DisplayName("VT-EU-11: éxito en verde y error en rojo")
    void estados() throws Exception {
        Label estado = enHiloFx(() -> {
            ventana.mostrarError("Fallo");
            return (Label) ventana.lookup("#etiquetaEstado");
        });
        assertEquals("Fallo", estado.getText());
        assertEquals(VentanaResponderEncuesta.ESTILO_ERROR, estado.getStyle());
        enHiloFx(() -> {
            ventana.mostrarExito("Gracias");
            return null;
        });
        assertEquals("Gracias", estado.getText());
        assertEquals(VentanaResponderEncuesta.ESTILO_EXITO, estado.getStyle());
    }

    @Test
    @DisplayName("VT-EU-12: limpiar vacía la cita, las valoraciones y el comentario, y deja el DNI")
    void limpiar() throws Exception {
        Object[] r = enHiloFx(() -> {
            ((TextField) ventana.lookup("#campoCita")).setText("CIT-001");
            ((TextField) ventana.lookup("#campoDni")).setText("12345678Z");
            for (String combo : COMBOS) {
                ((ComboBox<Integer>) ventana.lookup(combo)).setValue(3);
            }
            ((TextArea) ventana.lookup("#areaComentario")).setText("Bien");
            ventana.limpiar();
            return new Object[] {ventana.obtenerIdCita(), ventana.obtenerDniPaciente(), ventana.obtenerAtencion(),
                ventana.obtenerPuntualidad(), ventana.obtenerInstalaciones(), ventana.obtenerInformacion(),
                ventana.obtenerComentario()};
        });
        assertEquals("", r[0]);
        assertEquals("12345678Z", r[1]);
        for (int i = 2; i <= 5; i++) {
            assertNull(r[i]);
        }
        assertEquals("", r[6]);
    }

    @Test
    @DisplayName("VT-EU-13: el botón ejecuta la acción del controlador una vez")
    void boton() throws Exception {
        AtomicInteger pulsaciones = new AtomicInteger();
        enHiloFx(() -> {
            ventana.alPulsarEnviar(pulsaciones::incrementAndGet);
            ((Button) ventana.lookup("#botonEnviar")).fire();
            return null;
        });
        assertEquals(1, pulsaciones.get());
    }

    @Test
    @DisplayName("VT-EU-14: título del CdU9")
    void titulo() {
        assertTrue(VentanaResponderEncuesta.TITULO.contains("CdU9"));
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
