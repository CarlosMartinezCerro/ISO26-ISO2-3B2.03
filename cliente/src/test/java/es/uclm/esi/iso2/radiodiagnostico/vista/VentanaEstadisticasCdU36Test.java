package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.estadisticas.Estadisticas;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.PuntuacionMedia;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.PuntuacionMedico;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU36 · VentanaEstadisticas")
class VentanaEstadisticasCdU36Test {

    private VentanaEstadisticas ventana;

    @BeforeAll
    static void iniciarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @BeforeEach
    void crearVentana() throws Exception {
        ventana = enHiloFx(VentanaEstadisticas::new);
    }

    @Nested
    @DisplayName("Each use")
    class EachUse {

        @Test
        @DisplayName("VE-EU-02a: el botón invoca la acción registrada")
        void botonGenerarInvocaAccion() throws Exception {
            AtomicInteger llamadas = new AtomicInteger();
            enHiloFx(() -> {
                ventana.alPulsarGenerar(llamadas::incrementAndGet);
                ((Button) ventana.getChildren().get(0)).fire();
                return null;
            });

            assertEquals(1, llamadas.get());
        }

        @Test
        @DisplayName("VE-EU-01: el botón tiene texto e identificador esperados")
        void botonGenerarIdentificable() throws Exception {
            List<String> propiedades = enHiloFx(() -> {
                Button boton = (Button) ventana.getChildren().get(0);
                return List.of(boton.getText(), boton.getId());
            });

            assertEquals(List.of("Generar estadísticas", "botonGenerarEstadisticas"), propiedades);
        }

        @Test
        @DisplayName("VE-EU-02b: acción null falla al pulsar")
        void accionNulaFallaAlPulsar() throws Exception {
            enHiloFx(() -> {
                ventana.alPulsarGenerar(null);
                return null;
            });

            assertThrows(NullPointerException.class, () -> enHiloFx(() -> {
                ((Button) ventana.getChildren().get(0)).fire();
                return null;
            }));
        }

        @Test
        @DisplayName("VE-EU-03..04: el indicador de carga desactiva y reactiva el botón")
        void indicadorCarga() throws Exception {
            List<String> durante = enHiloFx(() -> {
                ventana.mostrarCargando(true);
                return List.of(
                        Boolean.toString(((Button) ventana.getChildren().get(0)).isDisabled()),
                        ((Label) ventana.getChildren().get(1)).getText());
            });
            List<String> despues = enHiloFx(() -> {
                ventana.mostrarCargando(false);
                return List.of(
                        Boolean.toString(((Button) ventana.getChildren().get(0)).isDisabled()),
                        ((Label) ventana.getChildren().get(1)).getText());
            });

            assertEquals(List.of("true", "Generando estadísticas..."), durante);
            assertEquals(List.of("false", ""), despues);
        }

        @Test
        @DisplayName("VE-EU-05: muestra estadísticas completas, totales y avisos")
        void muestraContenido() throws Exception {
            List<String> etiquetas = enHiloFx(() -> {
                ventana.mostrarEstadisticas(estadisticas(
                        "PRESENTES", "PRESENTES", "CON_PUNTUACIONES", "PRESENTE", "CON_AVISOS"));
                return textosContenido();
            });
            String avisos = enHiloFx(() -> ((Label) ventana.getChildren().get(3)).getText());

            assertTrue(etiquetas.contains("Pacientes: 7"));
            assertTrue(etiquetas.contains("Total de solicitudes: 5"));
            assertTrue(etiquetas.contains(
                    "Solicitudes por prioridad: URGENTE: 2, PREFERENTE: 1, ORDINARIO: 0"));
            assertTrue(etiquetas.contains("Puntuación media global: atención: 4.00, puntualidad: 3.00, "
                    + "instalaciones: 5.00, información: 4.00, global: 4.00 (2 encuestas)"));
            assertTrue(etiquetas.stream().anyMatch(texto -> texto.contains("12345678Z")));
            assertEquals("Avisos:\nAviso de prueba", avisos);
        }

        @Test
        @DisplayName("VE-EU-06..11: representa datos ausentes")
        void valoresNulos() throws Exception {
            List<String> etiquetas = enHiloFx(() -> {
                ventana.mostrarEstadisticas(estadisticas("NULL", "NULL", "SIN_PUNTUACIONES", "NULL", "SIN_AVISOS"));
                return textosContenido();
            });
            String avisos = enHiloFx(() -> ((Label) ventana.getChildren().get(3)).getText());

            assertTrue(etiquetas.contains("Total de solicitudes: No disponible"));
            assertTrue(etiquetas.contains("Solicitudes por prioridad: No disponible"));
            assertTrue(etiquetas.contains("No hay puntuaciones disponibles."));
            assertTrue(etiquetas.contains("Puntuación media global: No disponible"));
            assertEquals("", avisos);
        }

        @Test
        @DisplayName("VE-EU-12: Estadisticas null no se puede presentar")
        void estadisticasNulas() {
            assertThrows(NullPointerException.class,
                    () -> enHiloFx(() -> {
                        ventana.mostrarEstadisticas(null);
                        return null;
                    }));
        }

        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu36/ventana-prioridades.csv",
                delimiter = '|', numLinesToSkip = 1)
        @DisplayName("VE-EU-07a/b: prioridades ausentes se muestran como cero")
        void prioridadesAusentesMuestranCero(String id, String tokenMapa, String esperado) throws Exception {
            Map<String, Integer> prioridades = "VACIO".equals(tokenMapa)
                    ? Map.of() : Map.of("URGENTE", 2);
            List<String> etiquetas = enHiloFx(() -> {
                ventana.mostrarEstadisticas(new Estadisticas(
                        1, 1, 1, prioridades, 1, 0, 0, 0, 0,
                        List.of(), null, List.of()));
                return textosContenido();
            });

            assertTrue(etiquetas.contains("Solicitudes por prioridad: " + esperado), id);
        }

        @Test
        @DisplayName("VE-EU-09: muestra varias puntuaciones y representa valoraciones null")
        void variasPuntuaciones() throws Exception {
            List<String> etiquetas = enHiloFx(() -> {
                ventana.mostrarEstadisticas(new Estadisticas(
                        1, 1, 1, Map.of(), 1, 0, 0, 0, 0,
                        List.of(
                                new PuntuacionMedico("11111111A", null, 1.0, 5.0, null, 3.0, 1),
                                new PuntuacionMedico("22222222B", 2.0, 2.0, 2.0, 2.0, 2.0, 2)),
                        null, null));
                return textosContenido();
            });

            assertTrue(etiquetas.stream().anyMatch(texto -> texto.contains("11111111A")
                    && texto.contains("atención: No disponible")
                    && texto.contains("información: No disponible")));
            assertTrue(etiquetas.stream().anyMatch(texto -> texto.contains("22222222B")));
        }

        @Test
        @DisplayName("VE-EU-11: avisos null limpian el texto anterior")
        void avisosNulosLimpianEtiqueta() throws Exception {
            enHiloFx(() -> {
                ventana.mostrarEstadisticas(estadisticas(
                        "PRESENTES", "PRESENTES", "SIN_PUNTUACIONES", "NULL", "CON_AVISOS"));
                ventana.mostrarEstadisticas(new Estadisticas(
                        1, 1, 1, Map.of(), 1, 0, 0, 0, 0, List.of(), null, null));
                return null;
            });

            assertEquals("", enHiloFx(() -> ((Label) ventana.getChildren().get(3)).getText()));
        }

        @Test
        @DisplayName("VE-EU-13: mostrarError abre un diálogo modal que puede cerrarse")
        void muestraErrorModal() throws Exception {
            AtomicBoolean dialogoVisible = new AtomicBoolean();
            enHiloFx(() -> {
                Platform.runLater(() -> {
                    for (Window ventanaVisible : List.copyOf(Window.getWindows())) {
                        if (ventanaVisible.isShowing()) {
                            dialogoVisible.set(true);
                            ventanaVisible.hide();
                        }
                    }
                });
                ventana.mostrarError("Error de prueba");
                return null;
            });

            assertTrue(dialogoVisible.get());
        }
    }

    @Nested
    @DisplayName("Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu36/ventana-estadisticas-pairwise.csv",
                delimiter = '|', numLinesToSkip = 1)
        @DisplayName("VE-PW-01..08: combinaciones de estadísticas parciales")
        void presentaDatosSegunVector(String id, String conteos, String prioridades,
                                      String medicos, String media, String avisos) throws Exception {
            List<String> etiquetas = enHiloFx(() -> {
                ventana.mostrarEstadisticas(estadisticas(conteos, prioridades, medicos, media, avisos));
                return textosContenido();
            });
            String textoAvisos = enHiloFx(() -> ((Label) ventana.getChildren().get(3)).getText());

            assertTrue(etiquetas.contains("Pacientes: "
                    + ("NULL".equals(conteos) ? "No disponible" : "7")), id);
            assertTrue(etiquetas.contains("Total de solicitudes: "
                    + ("NULL".equals(conteos) ? "No disponible" : "5")), id);
            assertTrue(etiquetas.contains("Solicitudes por prioridad: "
                    + ("NULL".equals(prioridades) ? "No disponible"
                    : "URGENTE: 2, PREFERENTE: 1, ORDINARIO: 0")), id);
            assertEquals("SIN_PUNTUACIONES".equals(medicos),
                    etiquetas.contains("No hay puntuaciones disponibles."), id);
            assertTrue(etiquetas.stream().anyMatch(texto -> texto.startsWith("Puntuación media global: ")
                    && texto.contains("NULL".equals(media) ? "No disponible" : "4.00")), id);
            assertEquals("SIN_AVISOS".equals(avisos) ? "" : "Avisos:\nAviso de prueba",
                    textoAvisos, id);
        }
    }

    private List<String> textosContenido() {
        VBox contenido = (VBox) ((ScrollPane) ventana.getChildren().get(2)).getContent();
        return contenido.getChildren().stream()
                .filter(Label.class::isInstance)
                .map(Label.class::cast)
                .map(Label::getText)
                .toList();
    }

    private static Estadisticas estadisticas(String conteos, String prioridades, String medicos,
                                              String media, String avisos) {
        boolean todos = "PRESENTES".equals(conteos);
        return new Estadisticas(
                todos ? 7 : null,
                todos ? 3 : null,
                todos ? 2 : null,
                "NULL".equals(prioridades) ? null
                        : Map.of("URGENTE", 2, "PREFERENTE", 1, "ORDINARIO", 0),
                todos ? 4 : null,
                todos ? 1 : null,
                todos ? 1 : null,
                todos ? 1 : null,
                todos ? 1 : null,
                "SIN_PUNTUACIONES".equals(medicos) ? List.of()
                        : "CON_PUNTUACIONES".equals(medicos)
                        ? List.of(new PuntuacionMedico("12345678Z", 4.0, 3.0, 5.0, 4.0, 4.0, 2))
                        : List.of(),
                "NULL".equals(media) ? null : new PuntuacionMedia(4.0, 3.0, 5.0, 4.0, 4.0, 2),
                "SIN_AVISOS".equals(avisos) ? List.of() : List.of("Aviso de prueba"));
    }

    private static <T> T enHiloFx(Callable<T> accion) throws Exception {
        if (Platform.isFxApplicationThread()) {
            return accion.call();
        }
        FutureTask<T> tarea = new FutureTask<>(accion);
        Platform.runLater(tarea);
        try {
            return tarea.get(5, TimeUnit.SECONDS);
        } catch (ExecutionException error) {
            Throwable causa = error.getCause();
            if (causa instanceof Exception excepcion) {
                throw excepcion;
            }
            if (causa instanceof Error fallo) {
                throw fallo;
            }
            throw new IllegalStateException(causa);
        }
    }
}
