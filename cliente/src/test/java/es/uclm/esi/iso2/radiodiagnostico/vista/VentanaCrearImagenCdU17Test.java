package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import es.uclm.esi.iso2.radiodiagnostico.informe.DatosImagen;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU17, unidades VI, VL y VS. Diseño: docs/testing/CdU17-diseno-pruebas.md (4.7, 6.2, 6.3 y 7.2).
 * Solo están los casos que no cubre (o cubre en parte) {@link VentanaCrearImagenTest}.
 */
@DisplayName("CdU17 · VentanaCrearImagen")
class VentanaCrearImagenCdU17Test {

    private static final String[] TEXTOS_X1 = {"INF-001", "12345678Z", "MED-001"};
    private static final String[] CAMPOS = {"#campoInforme", "#campoPaciente", "#campoMedico"};

    @TempDir
    Path carpeta;

    private VentanaCrearImagen ventana;

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @BeforeEach
    void crearVentana() throws Exception {
        ventana = enHiloFx(VentanaCrearImagen::new);
    }

    @Nested
    @DisplayName("VI, VL y VS · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VI-EU-02 a VI-EU-04 (VI-EU-03: el test actual solo rellena el informe)")
        @CsvSource(delimiter = '|', value = {
                "VI-EU-02 | X2 X2 X2 Q2 Z3 | DATOS",
                "VI-EU-03 | X3 X3 X3 Q1 Z1 | NULO",
                "VI-EU-04 | X1 X2 X3 Q2 Z4 | NULO"})
        void obtenerDatosEachUse(String id, String entradas, String esperado) throws Exception {
            comprobar(id, entradas, esperado);
        }

        @Test
        @DisplayName("VL-EU-02: limpiar un formulario vacío")
        void limpiarFormularioVacio() throws Exception {
            enHiloFx(() -> {
                ventana.limpiar();
                return null;
            });

            comprobarFormularioLimpio();
        }

        @Test
        @DisplayName("VS-EU-01: al seleccionar un fichero se muestra su nombre")
        void seleccionarFicheroMuestraElNombre() throws Exception {
            Path fichero = Files.write(carpeta.resolve("torax.dcm"), new byte[] {1, 2, 3});

            String etiqueta = enHiloFx(() -> {
                ventana.seleccionarFichero(fichero);
                return ((Label) ventana.lookup("#etiquetaFichero")).getText();
            });

            assertEquals("torax.dcm", etiqueta);
        }
    }

    @Nested
    @DisplayName("VI · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VI-PW-01 a VI-PW-12")
        @CsvFileSource(resources = "/cdu17/vi-pairwise.csv", delimiter = '|')
        void obtenerDatosPairwise(String id, String entradas, String esperado) throws Exception {
            comprobar(id, entradas, esperado);
        }
    }

    /** Rellena la ventana con los códigos (informe, paciente, médico, tipo, fichero) y comprueba. */
    private void comprobar(String id, String entradas, String esperado) throws Exception {
        String[] codigos = entradas.trim().split("\\s+");
        Path fichero = fichero(codigos[4]);

        enHiloFx(() -> {
            for (int i = 0; i < CAMPOS.length; i++) {
                ((TextField) ventana.lookup(CAMPOS[i])).setText(texto(codigos[i], TEXTOS_X1[i]));
            }
            ComboBox<?> tipos = (ComboBox<?>) ventana.lookup("#comboTipoPrueba");
            if (codigos[3].equals("Q1")) {
                tipos.getSelectionModel().selectFirst();
            } else {
                tipos.getSelectionModel().selectLast();
            }
            if (fichero != null) {
                ventana.seleccionarFichero(fichero);
            }
            return null;
        });
        if (codigos[4].equals("Z4")) {
            Files.delete(fichero);
        }
        DatosImagen datos = enHiloFx(ventana::obtenerDatos);

        if (esperado.equals("NULO")) {
            assertNull(datos, id);
            return;
        }
        for (int i = 0; i < CAMPOS.length; i++) {
            String leido = switch (i) {
                case 0 -> datos.idInforme();
                case 1 -> datos.dniPaciente();
                default -> datos.idMedico();
            };
            assertEquals(codigos[i].equals("X2") ? "" : TEXTOS_X1[i], leido, id);
        }
        assertEquals(codigos[3].equals("Q1") ? "Radiografía" : "Resonancia magnética", datos.tipoPrueba(), id);
        assertEquals(fichero.getFileName().toString(), datos.nombreFichero(), id);
        assertArrayEquals(Files.readAllBytes(fichero), datos.contenido(), id);
    }

    private static String texto(String codigo, String textoX1) {
        return switch (codigo) {
            case "X1" -> textoX1;
            case "X2" -> "";
            case "X3" -> " " + textoX1 + " ";
            default -> throw new IllegalArgumentException(codigo);
        };
    }

    private Path fichero(String codigo) throws Exception {
        return switch (codigo) {
            case "Z1" -> null;
            case "Z2" -> Files.write(carpeta.resolve("torax.dcm"), new byte[] {1, 2, 3});
            case "Z3" -> Files.write(carpeta.resolve("vacio.png"), new byte[0]);
            case "Z4" -> Files.write(carpeta.resolve("borrado.jpg"), new byte[] {1, 2, 3});
            default -> throw new IllegalArgumentException(codigo);
        };
    }

    private void comprobarFormularioLimpio() throws Exception {
        enHiloFx(() -> {
            for (String campo : CAMPOS) {
                assertEquals("", ((TextField) ventana.lookup(campo)).getText(), campo);
            }
            assertEquals("Radiografía", ((ComboBox<?>) ventana.lookup("#comboTipoPrueba")).getValue());
            assertEquals(VentanaCrearImagen.SIN_FICHERO, ((Label) ventana.lookup("#etiquetaFichero")).getText());
            assertNull(ventana.obtenerDatos());
            return null;
        });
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
