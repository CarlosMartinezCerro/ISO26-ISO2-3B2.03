package es.uclm.esi.iso2.radiodiagnostico;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class AplicacionClienteMenuTest {

    @BeforeAll
    static void arrancarJavaFx() {
        try {
            Platform.startup(() -> Platform.setImplicitExit(false));
        } catch (IllegalStateException yaIniciado) {
            Platform.setImplicitExit(false);
        } catch (RuntimeException | UnsatisfiedLinkError sinPantalla) {
            Assumptions.assumeTrue(false, () -> "JavaFX no disponible: " + sinPantalla.getMessage());
        }
    }

    @Test
    void menuFiltraCategoriasYAbreLasVentanasDeSusOpciones() throws Exception {
        List<Stage> ventanasAbiertas = new ArrayList<>();
        try {
            enHiloFx(() -> {
                List<AplicacionCliente.GrupoMenu> grupos =
                        AplicacionCliente.crearGruposMenu("http://localhost:7070");
                List<Button> opciones = grupos.stream()
                        .flatMap(grupo -> grupo.opciones.stream())
                        .toList();

                assertEquals(5, grupos.size());
                assertEquals(36, opciones.size());
                assertTrue(opciones.stream().allMatch(opcion -> opcion.getOnAction() != null));

                AplicacionCliente.filtrarMenu(grupos, Set.of("GESTIONAR_PACIENTES"));
                assertEquals(6, grupos.stream()
                        .flatMap(grupo -> grupo.contenedor.getChildren().stream())
                        .count());
                assertTrue(grupos.get(0).panel.isVisible());
                assertFalse(grupos.get(1).panel.isVisible());
                assertFalse(grupos.get(2).panel.isVisible());
                assertTrue(grupos.get(3).panel.isVisible());
                assertFalse(grupos.get(4).panel.isVisible());

                Set<String> todosLosPermisos = opciones.stream()
                        .map(opcion -> AplicacionCliente.permisoMenu(opcion.getText()))
                        .collect(Collectors.toSet());
                AplicacionCliente.filtrarMenu(grupos, todosLosPermisos);

                for (int indiceGrupo = 0; indiceGrupo < grupos.size(); indiceGrupo++) {
                    AplicacionCliente.GrupoMenu grupo = grupos.get(indiceGrupo);
                    Button opcion = indiceGrupo == grupos.size() - 1
                            ? grupo.opciones.get(grupo.opciones.size() - 1)
                            : grupo.opciones.get(0);
                    Set<Window> ventanasPrevias = Window.getWindows().stream()
                            .filter(Window::isShowing)
                            .collect(Collectors.toSet());
                    opcion.fire();
                    List<Window> nuevasVentanas = Window.getWindows().stream()
                            .filter(Window::isShowing)
                            .filter(ventana -> !ventanasPrevias.contains(ventana))
                            .toList();

                    assertEquals(1, nuevasVentanas.size(), opcion.getText());
                    assertTrue(nuevasVentanas.get(0) instanceof Stage, opcion.getText());
                    Stage ventana = (Stage) nuevasVentanas.get(0);
                    assertNotNull(ventana.getScene(), opcion.getText());
                    assertTrue(ventana.getScene().getRoot().getClass().getName().contains(".vista.Ventana"),
                            opcion.getText());
                    assertFalse(ventana.getTitle().isBlank(), opcion.getText());
                    ventanasAbiertas.add(ventana);
                    ventana.hide();
                }
                return null;
            });
        } finally {
            enHiloFx(() -> {
                ventanasAbiertas.forEach(Stage::hide);
                return null;
            });
        }
    }

    private static <T> T enHiloFx(java.util.function.Supplier<T> accion) throws Exception {
        if (Platform.isFxApplicationThread()) {
            return accion.get();
        }
        CompletableFuture<T> resultado = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                resultado.complete(accion.get());
            } catch (Throwable error) {
                resultado.completeExceptionally(error);
            }
        });
        return resultado.get(60, TimeUnit.SECONDS);
    }
}