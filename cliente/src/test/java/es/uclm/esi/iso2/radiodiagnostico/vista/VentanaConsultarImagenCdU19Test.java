package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.fail;

import es.uclm.esi.iso2.radiodiagnostico.informe.ImagenConsultada;
import es.uclm.esi.iso2.radiodiagnostico.informe.ResumenImagen;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU19, unidades VN, VS, VL, VI y VP de {@link VentanaConsultarImagen}.
 * Diseño: docs/testing/CdU19-diseno-pruebas.md. Los diálogos de error no se prueban (bloquean).
 */
@DisplayName("CdU19 · VentanaConsultarImagen")
class VentanaConsultarImagenCdU19Test {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 11, 2, 9, 30);
    private static final List<ResumenImagen> DOS = List.of(
            new ResumenImagen("IMG-002", "INF-002", "Radiografía", FECHA, "torax.png"),
            new ResumenImagen("IMG-001", "INF-001", "TAC", FECHA.minusMonths(2), "craneo.dcm"));

    private VentanaConsultarImagen ventana;

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @BeforeEach
    void crearVentana() throws Exception {
        ventana = enHiloFx(VentanaConsultarImagen::new);
    }

    @Nested
    @DisplayName("VN · Each use: DNI escrito")
    class Dni {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VN-EU-01, 03 y 04 (VN-EU-02 ya está en VentanaConsultarImagenTest)")
        @CsvSource(delimiter = '|', value = {
                "VN-EU-01 | '12345678Z' | 12345678Z",
                "VN-EU-03 | '' | ''",
                "VN-EU-04 | '   ' | ''"})
        void dni(String id, String texto, String esperado) throws Exception {
            String dni = enHiloFx(() -> {
                ((TextField) ventana.lookup("#campoDni")).setText(texto);
                return ventana.obtenerDniPaciente();
            });
            assertEquals(esperado, dni, id);
        }
    }

    @Nested
    @DisplayName("VS · Each use: imagen seleccionada")
    class Seleccion {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VS-EU-01 y VS-EU-04 (VS-EU-02 y 03 ya están en VentanaConsultarImagenTest)")
        @CsvSource(delimiter = '|', value = {
                "VS-EU-01 | sin filas | ''",
                "VS-EU-04 | seleccionada y después otra búsqueda | ''"})
        void seleccion(String id, String estado, String esperado) throws Exception {
            String seleccionada = enHiloFx(() -> {
                switch (estado) {
                    case "sin filas" -> { }
                    case "filas sin selección" -> ventana.mostrarImagenes(DOS, "2 imagen(es) encontradas.");
                    case "segunda fila seleccionada" -> {
                        ventana.mostrarImagenes(DOS, "2 imagen(es) encontradas.");
                        tabla().getSelectionModel().select(1);
                    }
                    case "seleccionada y después otra búsqueda" -> {
                        ventana.mostrarImagenes(DOS, "2 imagen(es) encontradas.");
                        tabla().getSelectionModel().select(0);
                        ventana.mostrarImagenes(List.of(DOS.get(1)), "1 imagen(es) encontradas.");
                    }
                    default -> fail(estado);
                }
                return ventana.obtenerImagenSeleccionada();
            });
            assertEquals(esperado.isEmpty() ? null : esperado, seleccionada, id);
        }
    }

    @Nested
    @DisplayName("VL · Each use: mostrar el listado")
    class Listado {

        @Test
        @DisplayName("VL-EU-01: cada columna muestra su dato, con la fecha dd/MM/yyyy HH:mm")
        void columnas() throws Exception {
            List<List<Object>> filas = enHiloFx(() -> {
                ventana.mostrarImagenes(DOS, "2 imagen(es) encontradas.");
                List<List<Object>> datos = new ArrayList<>();
                for (int fila = 0; fila < 2; fila++) {
                    List<Object> valores = new ArrayList<>();
                    for (int columna = 0; columna < 5; columna++) {
                        valores.add(tabla().getColumns().get(columna).getCellData(fila));
                    }
                    datos.add(valores);
                }
                datos.add(List.of(((Label) ventana.lookup("#etiquetaEstado")).getText()));
                return datos;
            });
            assertEquals(List.of(
                    List.of("IMG-002", "INF-002", "Radiografía", "02/11/2026 09:30", "torax.png"),
                    List.of("IMG-001", "INF-001", "TAC", "02/09/2026 09:30", "craneo.dcm"),
                    List.of("2 imagen(es) encontradas.")), filas);
        }

        @Test
        @DisplayName("VL-EU-02: lista vacía")
        void vacia() throws Exception {
            List<Object> estado = enHiloFx(() -> {
                ventana.mostrarImagenes(DOS, "2 imagen(es) encontradas.");
                ventana.mostrarImagenes(List.of(), "El paciente 12345678Z no tiene imágenes disponibles.");
                return List.of(tabla().getItems().size(), ((Label) ventana.lookup("#etiquetaEstado")).getText());
            });
            assertEquals(List.of(0, "El paciente 12345678Z no tiene imágenes disponibles."), estado);
        }

        @Test
        @DisplayName("VL-EU-03: un listado nuevo borra la imagen que se estaba viendo")
        void borraDetalle() throws Exception {
            List<Object> estado = enHiloFx(() -> {
                ventana.mostrarImagen(imagen(png(4, 4)));
                ventana.mostrarImagenes(DOS, "2 imagen(es) encontradas.");
                return Arrays.asList(((TextArea) ventana.lookup("#areaDatos")).getText(),
                        ((ImageView) ventana.lookup("#vistaPrevia")).getImage(),
                        ((Label) ventana.lookup("#etiquetaVistaPrevia")).getText());
            });
            assertEquals(Arrays.asList("", null, ""), estado);
        }
    }

    @Nested
    @DisplayName("VI · Each use: mostrar una imagen")
    class MostrarImagen {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VI-EU-01 a VI-EU-05")
        @CsvSource(delimiter = '|', value = {
                "VI-EU-01 | PNG | true",
                "VI-EU-02 | JPG | true",
                "VI-EU-03 | DICOM | false",
                "VI-EU-04 | VACIO | false",
                "VI-EU-05 | PNG_ROTO | false"})
        void mostrar(String id, String contenido, boolean conVistaPrevia) throws Exception {
            List<Object> estado = enHiloFx(() -> {
                ventana.mostrarImagen(imagen(bytes(contenido)));
                return Arrays.asList(((TextArea) ventana.lookup("#areaDatos")).getText(),
                        ((ImageView) ventana.lookup("#vistaPrevia")).getImage() != null,
                        ((Label) ventana.lookup("#etiquetaVistaPrevia")).getText());
            });
            assertEquals("Imagen: IMG-002\nInforme: INF-002\nPaciente: 12345678Z\nTipo de prueba: Radiografía"
                    + "\nFecha: 02/11/2026 09:30\nFichero: torax.png\nRIS/PACS: pacs://IMG-002", estado.get(0), id);
            assertEquals(conVistaPrevia, estado.get(1), id);
            assertEquals(conVistaPrevia ? "" : VentanaConsultarImagen.SIN_VISTA_PREVIA, estado.get(2), id);
        }
    }

    @Nested
    @DisplayName("VP · Each use: vista previa")
    class VistaPrevia {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VP-EU-03 a VP-EU-07 (VP-EU-01 y 02 ya están en VentanaConsultarImagenTest)")
        @CsvSource(delimiter = '|', value = {
                "VP-EU-03 = VP-DC-03 | PNG | 4",
                "VP-EU-04 | PNG_1X1 | 1",
                "VP-EU-05 | JPG | 4",
                "VP-EU-06 = VP-DC-02 | DICOM | 0",
                "VP-EU-07 | PNG_ROTO | 0"})
        void vistaPrevia(String id, String contenido, int ancho) throws Exception {
            Image imagen = enHiloFx(() -> VentanaConsultarImagen.crearVistaPrevia(bytes(contenido)));
            if (ancho == 0) {
                assertNull(imagen, id);
            } else {
                assertEquals(ancho, (int) imagen.getWidth(), id);
            }
        }
    }

    private static byte[] bytes(String tipo) {
        return switch (tipo) {
            case "NULO" -> null;
            case "VACIO" -> new byte[0];
            case "PNG" -> codificar("png", 4);
            case "PNG_1X1" -> codificar("png", 1);
            case "JPG" -> codificar("jpg", 4);
            case "DICOM" -> dicom();
            case "PNG_ROTO" -> Arrays.copyOf(codificar("png", 4), 20);
            default -> throw new IllegalArgumentException(tipo);
        };
    }

    private static byte[] png(int lado, int alto) {
        return codificar("png", lado);
    }

    private static byte[] codificar(String formato, int lado) {
        try (ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            ImageIO.write(new BufferedImage(lado, lado, BufferedImage.TYPE_INT_RGB), formato, salida);
            return salida.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Cabecera DICOM: 128 bytes de preámbulo y «DICM». */
    private static byte[] dicom() {
        byte[] contenido = new byte[200];
        System.arraycopy("DICM".getBytes(StandardCharsets.US_ASCII), 0, contenido, 128, 4);
        return contenido;
    }

    private static ImagenConsultada imagen(byte[] contenido) {
        return new ImagenConsultada("IMG-002", "INF-002", "12345678Z", "Radiografía", FECHA,
                "torax.png", contenido, "pacs://IMG-002");
    }

    @SuppressWarnings("unchecked")
    private TableView<ResumenImagen> tabla() {
        return (TableView<ResumenImagen>) ventana.lookup("#tablaImagenes");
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
