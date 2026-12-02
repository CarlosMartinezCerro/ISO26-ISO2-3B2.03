package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;

import es.uclm.esi.iso2.radiodiagnostico.notificacion.DatosNotificacion;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.NotificacionEnviada;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU5, unidades VD ({@code obtenerDatos}), VN ({@code obtenerDniPaciente}), VH ({@code mostrarHistorial}),
 * VL ({@code limpiarMensaje}) y VC ({@code descripcion}) de {@link VentanaNotificar}.
 * Diseño: docs/testing/CdU5-diseno-pruebas.md. Los diálogos no se prueban (bloquean).
 */
@DisplayName("CdU5 · VentanaNotificar")
@SuppressWarnings("unchecked")
class VentanaNotificarCdU5Test {

    private VentanaNotificar ventana;

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @BeforeEach
    void crearVentana() throws Exception {
        ventana = enHiloFx(VentanaNotificar::new);
    }

    @Nested
    @DisplayName("VD · Pairwise (= producto cartesiano): datos del formulario")
    class Datos {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VD-PW-01 a VD-PW-06")
        @CsvSource(delimiter = '|', nullValues = "NULL", value = {
                "VD-PW-01 = VD-DC-02 | SMS | normales | 12345678Z;SMS;Aviso;Hola",
                "VD-PW-02 | SMS | con espacios | 12345678Z;SMS;Aviso;Hola",
                "VD-PW-03 | APLICACION | normales | 12345678Z;APLICACION;Aviso;Hola",
                "VD-PW-04 | APLICACION | vacíos | ;APLICACION;;",
                "VD-PW-05 = VD-DC-01 | NULL | normales | NULL",
                "VD-PW-06 | NULL | vacíos | NULL"})
        void datos(String id, String canal, String textos, String esperado) throws Exception {
            DatosNotificacion datos = enHiloFx(() -> {
                switch (textos) {
                    case "normales" -> rellenar("12345678Z", "Aviso", "Hola");
                    case "con espacios" -> rellenar("  12345678Z ", "  Aviso ", "\n Hola \n");
                    default -> rellenar("", "   ", "");
                }
                ((ComboBox<String>) ventana.lookup("#comboCanal")).setValue(canal);
                return ventana.obtenerDatos();
            });
            if (esperado == null) {
                assertEquals(null, datos, id);
            } else {
                String[] p = esperado.split(";", -1);
                assertEquals(new DatosNotificacion(p[0], p[1], p[2], p[3]), datos, id);
            }
        }
    }

    @Nested
    @DisplayName("VN · Each use: DNI")
    class Dni {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VN-EU-01 a VN-EU-03")
        @CsvSource(delimiter = '|', value = {"VN-EU-01 | '12345678Z' | 12345678Z", "VN-EU-02 | '' | ''",
                "VN-EU-03 | '   ' | ''"})
        void dni(String id, String texto, String esperado) throws Exception {
            String dni = enHiloFx(() -> {
                rellenar(texto, "", "");
                return ventana.obtenerDniPaciente();
            });
            assertEquals(esperado, dni, id);
        }
    }

    @Nested
    @DisplayName("VH · Each use: historial")
    class Historial {

        @Test
        @DisplayName("VH-EU-01: cada columna muestra su dato; APLICACION se ve como «Aplicación»; fecha nula vacía")
        void columnas() throws Exception {
            List<NotificacionEnviada> dos = List.of(
                    new NotificacionEnviada("NOT-002", "12345678Z", "GENERAL", "APLICACION", "12345678Z", "B", "b",
                            LocalDateTime.of(2026, 12, 2, 9, 5)),
                    new NotificacionEnviada("NOT-001", "12345678Z", "GENERAL", "SMS", "600111222", "A", "a", null));
            List<List<Object>> filas = enHiloFx(() -> {
                ventana.mostrarHistorial(dos, "2 notificación(es) encontradas.");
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
            assertEquals(List.of(List.of("02/12/2026 09:05", "Aplicación", "12345678Z", "B", "b"),
                    List.of("", "SMS", "600111222", "A", "a"), List.of("2 notificación(es) encontradas.")), filas);
        }

        @Test
        @DisplayName("VH-EU-02: un historial vacío sustituye al anterior")
        void vacio() throws Exception {
            List<Object> estado = enHiloFx(() -> {
                ventana.mostrarHistorial(List.of(new NotificacionEnviada("NOT-001", "1", "GENERAL", "SMS", "6", "A",
                        "a", null)), "1");
                ventana.mostrarHistorial(List.of(), "");
                return List.of(tabla().getItems().size(), ((Label) ventana.lookup("#etiquetaEstado")).getText());
            });
            assertEquals(List.of(0, ""), estado);
        }
    }

    @Test
    @DisplayName("VL-EU-01: limpiar vacía asunto y mensaje y deja DNI y canal")
    void limpiar() throws Exception {
        List<Object> estado = enHiloFx(() -> {
            rellenar("12345678Z", "Aviso", "Hola");
            ((ComboBox<String>) ventana.lookup("#comboCanal")).setValue("SMS");
            ventana.limpiarMensaje();
            return Arrays.asList(((TextField) ventana.lookup("#campoDni")).getText(),
                    ((ComboBox<String>) ventana.lookup("#comboCanal")).getValue(),
                    ((TextField) ventana.lookup("#campoAsunto")).getText(),
                    ((TextArea) ventana.lookup("#areaMensaje")).getText());
        });
        assertEquals(Arrays.asList("12345678Z", "SMS", "", ""), estado);
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("VC-EU-01 a VC-EU-04: texto de cada canal (VC-DC)")
    @CsvSource(delimiter = '|', nullValues = "NULL", value = {"VC-EU-01 | APLICACION | Aplicación",
            "VC-EU-02 | SMS | SMS", "VC-EU-03 | aplicacion | aplicacion", "VC-EU-04 | NULL | NULL"})
    void descripcion(String id, String canal, String esperado) {
        assertEquals(esperado, VentanaNotificar.descripcion(canal), id);
    }

    private void rellenar(String dni, String asunto, String mensaje) {
        ((TextField) ventana.lookup("#campoDni")).setText(dni);
        ((TextField) ventana.lookup("#campoAsunto")).setText(asunto);
        ((TextArea) ventana.lookup("#areaMensaje")).setText(mensaje);
    }

    @SuppressWarnings("unchecked")
    private TableView<NotificacionEnviada> tabla() {
        return (TableView<NotificacionEnviada>) ventana.lookup("#tablaHistorial");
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
