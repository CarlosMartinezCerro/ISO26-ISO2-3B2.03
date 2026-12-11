package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import es.uclm.esi.iso2.radiodiagnostico.informe.DatosImagen;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * CdU40, unidad VG ({@link VentanaGuardarImagenLocal}). Los diálogos de ficheros se sustituyen con
 * {@code usarSelectores}; {@code mostrarExito} y {@code mostrarError} abren un diálogo que bloquea y no se
 * prueban aquí. Diseño: docs/testing/CdU40-diseno-pruebas.md.
 */
@DisplayName("CdU40 · VentanaGuardarImagenLocal")
class VentanaGuardarImagenLocalCdU40Test {

    @TempDir
    Path carpeta;

    private VentanaGuardarImagenLocal ventana;
    private final List<String> sugeridos = new ArrayList<>();

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @BeforeEach
    void crearVentana() throws Exception {
        ventana = enHiloFx(VentanaGuardarImagenLocal::new);
    }

    @Test
    @DisplayName("VG-EU-01: sin fichero elegido, el nombre y el contenido son null")
    void sinFichero() throws Exception {
        DatosImagen datos = enHiloFx(() -> {
            texto("#campoInformeLocal").setText("INF-001");
            return ventana.obtenerDatos();
        });

        assertEquals("INF-001", datos.idInforme());
        assertEquals("Radiografía", datos.tipoPrueba());
        assertNull(datos.nombreFichero());
        assertNull(datos.contenido());
    }

    @Test
    @DisplayName("VG-EU-02: con el botón Seleccionar se elige la imagen y se leen sus bytes")
    void conFichero() throws Exception {
        Path imagen = Files.write(carpeta.resolve("rodilla.png"), new byte[] {1, 2, 3});

        DatosImagen datos = enHiloFx(() -> {
            ventana.usarSelectores(sinUso -> imagen.toFile(), nombre -> null);
            ((Button) ventana.lookup("#botonSeleccionarLocal")).fire();
            return ventana.obtenerDatos();
        });

        assertEquals("rodilla.png", datos.nombreFichero());
        assertArrayEquals(new byte[] {1, 2, 3}, datos.contenido());
        assertEquals("rodilla.png", enHiloFx(() -> ((Label) ventana.lookup("#etiquetaFicheroLocal")).getText()));
    }

    @Test
    @DisplayName("VG-EU-03: si el fichero ya no se puede leer, el nombre está y el contenido es null")
    void ficheroBorrado() throws Exception {
        Path imagen = Files.write(carpeta.resolve("rodilla.png"), new byte[] {1});

        DatosImagen datos = enHiloFx(() -> {
            ventana.seleccionarFichero(imagen);
            try {
                Files.delete(imagen);
            } catch (java.io.IOException e) {
                throw new IllegalStateException(e);
            }
            return ventana.obtenerDatos();
        });

        assertEquals("rodilla.png", datos.nombreFichero());
        assertNull(datos.contenido());
    }

    @Test
    @DisplayName("VG-EU-04: elegirDestino pasa el nombre propuesto al diálogo y devuelve la ruta, o null si se cancela")
    void elegirDestino() throws Exception {
        File elegido = carpeta.resolve("guardada.json").toFile();

        Path[] destinos = enHiloFx(() -> {
            ventana.usarSelectores(sinUso -> null, nombre -> {
                sugeridos.add(nombre);
                return sugeridos.size() == 1 ? elegido : null;
            });
            return new Path[] {ventana.elegirDestino("imagen-local-2026-12-11.json"),
                ventana.elegirDestino("otra.json")};
        });

        assertEquals(elegido.toPath(), destinos[0]);
        assertNull(destinos[1]);
        assertEquals(List.of("imagen-local-2026-12-11.json", "otra.json"), sugeridos);
    }

    @Test
    @DisplayName("VG-EU-05: limpiar deja el formulario como al abrirlo")
    void limpiar() throws Exception {
        Path imagen = Files.write(carpeta.resolve("rodilla.png"), new byte[] {1});

        DatosImagen datos = enHiloFx(() -> {
            texto("#campoInformeLocal").setText("INF-001");
            texto("#campoPacienteLocal").setText("12345678Z");
            texto("#campoMedicoLocal").setText("MED-001");
            combo().getSelectionModel().select("TAC");
            ventana.seleccionarFichero(imagen);
            ventana.limpiar();
            return ventana.obtenerDatos();
        });

        assertEquals(List.of("", "", "", "Radiografía"),
                List.of(datos.idInforme(), datos.dniPaciente(), datos.idMedico(), datos.tipoPrueba()));
        assertNull(datos.nombreFichero());
        assertEquals(VentanaGuardarImagenLocal.SIN_FICHERO,
                enHiloFx(() -> ((Label) ventana.lookup("#etiquetaFicheroLocal")).getText()));
    }

    @Test
    @DisplayName("VG-EU-06: el botón Guardar llama a su acción")
    void botonGuardar() throws Exception {
        AtomicInteger veces = new AtomicInteger();

        enHiloFx(() -> {
            ventana.alPulsarGuardar(veces::incrementAndGet);
            ((Button) ventana.lookup("#botonGuardarImagenLocal")).fire();
            return null;
        });

        assertEquals(1, veces.get());
    }

    @Test
    @DisplayName("VG-EU-07: si se cancela el diálogo de la imagen, no cambia el fichero elegido")
    void cancelarSeleccion() throws Exception {
        DatosImagen datos = enHiloFx(() -> {
            ventana.usarSelectores(sinUso -> null, nombre -> null);
            ((Button) ventana.lookup("#botonSeleccionarLocal")).fire();
            return ventana.obtenerDatos();
        });

        assertNull(datos.nombreFichero());
    }

    private TextField texto(String id) {
        return (TextField) ventana.lookup(id);
    }

    @SuppressWarnings("unchecked")
    private ComboBox<String> combo() {
        return (ComboBox<String>) ventana.lookup("#comboTipoPruebaLocal");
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
