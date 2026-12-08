package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.AplicacionCliente;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Verifica que la entrada de CdU15 del menú abre la vista compartida con CdU14. */
class AplicacionClienteCdU15Test {

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @Test
    @DisplayName("AC-CdU15-01: el menú abre la ventana compartida de consulta de estado")
    void menuCdU15AbreVentanaConsultarEstado() throws Exception {
        Stage principal = enHiloFx(Stage::new);
        try {
            enHiloFx(() -> {
                new AplicacionCliente().start(principal);
                Parent raiz = principal.getScene().getRoot();
                VBox menu = raiz instanceof ScrollPane sp && sp.getContent() instanceof VBox v
                        ? v
                        : (VBox) raiz;
                Button opcion = menu.getChildren().stream()
                        .filter(Button.class::isInstance)
                        .map(Button.class::cast)
                        .filter(boton -> boton.getText().startsWith("CdU14 · Consultar estado"))
                        .findFirst()
                        .orElseThrow();
                opcion.fire();
                return null;
            });

            boolean abreVistaCompartida = enHiloFx(() -> Window.getWindows().stream()
                    .filter(Window::isShowing)
                    .filter(Stage.class::isInstance)
                    .map(Stage.class::cast)
                    .anyMatch(stage -> stage.getTitle().equals(VentanaConsultarEstado.TITULO)
                            && stage.getScene() != null
                            && stage.getScene().getRoot() instanceof VentanaConsultarEstado));
            assertTrue(abreVistaCompartida);
        } finally {
            enHiloFx(() -> {
                Window.getWindows().stream().filter(Window::isShowing).forEach(Window::hide);
                return null;
            });
        }
    }

    private static <T> T enHiloFx(Supplier<T> accion) throws Exception {
        CompletableFuture<T> resultado = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                resultado.complete(accion.get());
            } catch (Throwable error) {
                resultado.completeExceptionally(error);
            }
        });
        return resultado.get(10, TimeUnit.SECONDS);
    }
}
