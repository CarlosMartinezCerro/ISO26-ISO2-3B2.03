package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

class VentanaSolicitarPruebaCdU12Test {
    private VentanaSolicitarPrueba ventana;

    @BeforeAll static void iniciar() { JavaFxEnTests.arrancarOOmitir(); }
    @BeforeEach void crear() throws Exception { ventana = enHiloFx(VentanaSolicitarPrueba::new); }

    @Nested class EachUse {
        @Test @DisplayName("VM-EU-01 · PX-1 corregido")
        void actualizaCatalogoYLimpiaSeleccion() throws Exception {
            enHiloFx(() -> {
                ventana.mostrarPruebas(List.of("TAC", "Radiografía"));
                @SuppressWarnings("unchecked") ComboBox<String> combo = (ComboBox<String>) ventana.lookup("#comboPrueba");
                combo.setValue("TAC"); ventana.mostrarPruebas(List.of("Resonancia magnética"));
                assertEquals(List.of("Resonancia magnética"), combo.getItems());
                assertNull(ventana.obtenerTipoPrueba()); return null;
            });
        }

        @Test @DisplayName("VM-EU-02")
        void reflejaEstadoDeEnvioEnBoton() throws Exception {
            enHiloFx(() -> {
                Button boton = (Button) ventana.lookup("#botonSolicitar");
                ventana.establecerEnviando(true); assertTrue(boton.isDisabled());
                ventana.establecerEnviando(false); assertFalse(boton.isDisabled()); return null;
            });
        }

        @Test @DisplayName("VM-EU-03")
        void obtieneSeleccionYDisparaCallback() throws Exception {
            AtomicBoolean disparada = new AtomicBoolean();
            enHiloFx(() -> {
                ventana.mostrarPruebas(List.of("TAC"));
                ((ComboBox<String>) ventana.lookup("#comboPrueba")).setValue("TAC");
                ((ComboBox<String>) ventana.lookup("#comboPrioridad")).setValue("URGENTE");
                ((TextField) ventana.lookup("#dniPaciente")).setText("00000002W");
                ventana.alPulsarSolicitar(() -> disparada.set(true));
                assertEquals("TAC", ventana.obtenerTipoPrueba()); assertEquals("URGENTE", ventana.obtenerPrioridad());
                assertEquals("00000002W", ventana.obtenerDniPaciente());
                ((Button) ventana.lookup("#botonSolicitar")).fire(); return null;
            });
            assertTrue(disparada.get());
        }
    }

    private static <T> T enHiloFx(Supplier<T> tarea) throws Exception {
        CompletableFuture<T> resultado = new CompletableFuture<>();
        Platform.runLater(() -> { try { resultado.complete(tarea.get()); } catch (Throwable e) { resultado.completeExceptionally(e); } });
        return resultado.get(10, TimeUnit.SECONDS);
    }
}
