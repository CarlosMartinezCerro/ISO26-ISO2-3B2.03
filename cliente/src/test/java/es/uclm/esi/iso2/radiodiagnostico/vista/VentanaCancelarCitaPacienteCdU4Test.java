package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.cita.DatosCancelacionCitaPaciente;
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
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU4, unidades VA, VL y VB. Diseño: docs/testing/CdU4-diseno-pruebas.md (4.5, 7.3 y 9).
 * {@code confirmarCancelacion}, {@code mostrarExito} y {@code mostrarError} abren un diálogo que
 * bloquea hasta que alguien lo cierra, por eso no se prueban aquí (se prueban con la vista falsa del
 * controlador).
 */
@DisplayName("CdU4 · VentanaCancelarCitaPaciente")
class VentanaCancelarCitaPacienteCdU4Test {

    private VentanaCancelarCitaPaciente ventana;

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @BeforeEach
    void crearVentana() throws Exception {
        ventana = enHiloFx(VentanaCancelarCitaPaciente::new);
    }

    @Nested
    @DisplayName("VA, VL y VB · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VA: cada valor al menos una vez")
        @CsvSource(delimiter = '|', value = {
                "VA-EU-01 = VA-MC-04 | X1 X1 X1 | DATOS",
                "VA-EU-02 | X2 X2 X2 | NULO",
                "VA-EU-03 | X3 X3 X3 | DATOS",
                "VA-EU-04 | X4 X4 X4 | NULO"})
        void obtenerDatosEachUse(String id, String entradas, String esperado) throws Exception {
            comprobar(id, entradas, esperado);
        }

        @Test
        @DisplayName("VL-EU-01: limpiar vacía los tres campos")
        void limpiarVaciaElFormulario() throws Exception {
            enHiloFx(() -> {
                rellenar("X1", "X1", "X1");
                ventana.limpiar();
                return null;
            });

            enHiloFx(() -> {
                assertEquals("", ((TextField) ventana.lookup("#campoCitaPaciente")).getText());
                assertEquals("", ((TextField) ventana.lookup("#campoDniPaciente")).getText());
                assertEquals("", ((TextArea) ventana.lookup("#campoMotivoPaciente")).getText());
                assertNull(ventana.obtenerDatos());
                return null;
            });
        }

        @Test
        @DisplayName("VB-EU-01: al pulsar el botón se ejecuta la acción del controlador")
        void pulsarElBotonEjecutaLaAccion() throws Exception {
            AtomicBoolean ejecutada = new AtomicBoolean(false);

            enHiloFx(() -> {
                ventana.alPulsarCancelar(() -> ejecutada.set(true));
                ((Button) ventana.lookup("#botonCancelarCitaPaciente")).fire();
                return null;
            });

            assertTrue(ejecutada.get());
        }
    }

    @Nested
    @DisplayName("VA · Pairwise y MC/DC")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VA-PW-01 a VA-PW-16")
        @CsvFileSource(resources = "/cdu4/va-pairwise.csv", delimiter = '|')
        void obtenerDatosPairwise(String id, String entradas, String esperado) throws Exception {
            comprobar(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("MC/DC de «código vacío O DNI vacío O motivo vacío»")
        @CsvSource(delimiter = '|', value = {
                "VA-MC-01 | X2 X1 X1 | NULO",
                "VA-MC-02 | X1 X2 X1 | NULO",
                "VA-MC-03 | X1 X1 X2 | NULO"})
        void mcdcPairwise(String id, String entradas, String esperado) throws Exception {
            comprobar(id, entradas, esperado);
        }
    }

    /** Rellena la ventana con los códigos (código, DNI, motivo) y comprueba lo que devuelve. */
    private void comprobar(String id, String entradas, String esperado) throws Exception {
        String[] codigos = entradas.trim().split("\\s+");

        DatosCancelacionCitaPaciente datos = enHiloFx(() -> {
            rellenar(codigos[0], codigos[1], codigos[2]);
            return ventana.obtenerDatos();
        });

        if (esperado.equals("NULO")) {
            assertNull(datos, id);
        } else {
            assertEquals(new DatosCancelacionCitaPaciente("CITA-SOL-001", "12345678Z", "No puedo acudir"),
                    datos, id);
        }
    }

    private void rellenar(String codigo, String dni, String motivo) {
        ((TextField) ventana.lookup("#campoCitaPaciente")).setText(texto(codigo, "CITA-SOL-001"));
        ((TextField) ventana.lookup("#campoDniPaciente")).setText(texto(dni, "12345678Z"));
        ((TextArea) ventana.lookup("#campoMotivoPaciente")).setText(texto(motivo, "No puedo acudir"));
    }

    private static String texto(String codigo, String textoX1) {
        return switch (codigo) {
            case "X1" -> textoX1;
            case "X2" -> "";
            case "X3" -> " " + textoX1 + " ";
            case "X4" -> "   ";
            default -> throw new IllegalArgumentException(codigo);
        };
    }

    /** Ejecuta la acción en el hilo de JavaFX y espera su resultado. */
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
