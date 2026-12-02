package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.cita.DatosCancelacionCita;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.TextInputControl;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas de la ventana del CdU27 diseñadas en {@code docs/testing/CdU27-diseno-pruebas.md}
 * (unidades VD, VL y VB). Los diálogos no se prueban porque bloquean hasta que alguien los cierra.
 * Si no hay pantalla (por ejemplo en el CI) los tests se omiten.
 */
@DisplayName("CdU27 · Ventana de cancelar cita")
class VentanaCancelarCitaCdU27Test {

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @Nested
    @DisplayName("VD · Each use y MC/DC")
    class ObtenerDatos {

        @ParameterizedTest(name = "{0} · código {1}, motivo {2} → {3}")
        @CsvSource(delimiter = '|', value = {
                "VD-EU-01 | A1 | B1 | CITA-SOL-001 + Avería del equipo",
                "VD-EU-02 | A2 | B2 | CITA-SOL-001 + Avería del equipo",
                "VD-EU-03 | A3 | B1 | null",
                "VD-EU-04 | A4 | B1 | null",
                "VD-EU-05 | A1 | B3 | null",
                "VD-EU-06 | A1 | B4 | null",
        })
        @DisplayName("VD · obtenerDatos (apartado 6.3; VD-EU-01, 03 y 05 son el MC/DC de d1)")
        void obtenerDatos(String id, String codigo, String motivo, String esperado) throws Exception {
            VentanaCancelarCita ventana = enHiloFx(VentanaCancelarCita::new);
            DatosCancelacionCita datos = enHiloFx(() -> {
                escribir(ventana, "#campoCitaCancelar", texto(codigo));
                escribir(ventana, "#campoMotivo", texto(motivo));
                return ventana.obtenerDatos();
            });

            assertEquals(esperado.equals("null") ? null
                    : new DatosCancelacionCita("CITA-SOL-001", "Avería del equipo"), datos, id);
        }
    }

    @Nested
    @DisplayName("VL y VB · Each use")
    class LimpiarYBoton {

        @Test
        @DisplayName("VL-EU-01 · limpiar vacía los dos campos")
        void limpiar() throws Exception {
            VentanaCancelarCita ventana = enHiloFx(VentanaCancelarCita::new);
            String[] textos = enHiloFx(() -> {
                escribir(ventana, "#campoCitaCancelar", "CITA-SOL-001");
                escribir(ventana, "#campoMotivo", "Avería del equipo");
                ventana.limpiar();
                return new String[] {
                    ((TextInputControl) ventana.lookup("#campoCitaCancelar")).getText(),
                    ((TextInputControl) ventana.lookup("#campoMotivo")).getText()};
            });

            assertEquals("", textos[0]);
            assertEquals("", textos[1]);
        }

        @Test
        @DisplayName("VB-EU-01 · el botón ejecuta la acción del controlador")
        void boton() throws Exception {
            VentanaCancelarCita ventana = enHiloFx(VentanaCancelarCita::new);
            AtomicBoolean pulsado = new AtomicBoolean();

            enHiloFx(() -> {
                ventana.alPulsarCancelar(() -> pulsado.set(true));
                ((Button) ventana.lookup("#botonCancelarCita")).fire();
                return null;
            });

            assertTrue(pulsado.get());
        }
    }

    private static String texto(String codigo) {
        return switch (codigo) {
            case "A1" -> "CITA-SOL-001";
            case "A2" -> "  CITA-SOL-001\t";
            case "A3", "B3" -> "";
            case "A4", "B4" -> "   ";
            case "B1" -> "Avería del equipo";
            case "B2" -> "\n Avería del equipo  ";
            default -> throw new IllegalArgumentException(codigo);
        };
    }

    private static void escribir(VentanaCancelarCita ventana, String id, String texto) {
        ((TextInputControl) ventana.lookup(id)).setText(texto);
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
