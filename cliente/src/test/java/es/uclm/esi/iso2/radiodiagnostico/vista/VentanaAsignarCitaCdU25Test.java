package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import es.uclm.esi.iso2.radiodiagnostico.cita.DatosAsignacionCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.SolicitudPendiente;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableView;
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
 * CdU25, unidades VD y VM (VentanaAsignarCita). Diseño: docs/testing/CdU25-diseno-pruebas.md.
 * Si no hay pantalla (por ejemplo en GitHub Actions) los tests se omiten, como el resto de ventanas.
 */
@DisplayName("CdU25 · VentanaAsignarCita")
class VentanaAsignarCitaCdU25Test {

    private static final List<SolicitudPendiente> SOLICITUDES = List.of(
            new SolicitudPendiente("SOL-002", "01234567L", "TAC", "URGENTE"),
            new SolicitudPendiente("SOL-001", "12345678Z", "Radiografía", "ORDINARIO"));

    /** Texto escrito en el campo de fecha (W2 elige la fecha en el calendario y no escribe nada). */
    private static final Map<String, String> TEXTO_FECHA = Map.of(
            "W1", "", "W3", "03/12/2026", "W4", " 03/12/2026 ", "W5", "mañana",
            "W6", "31/02/2027", "W7", "29/02/2028", "W8", "29/02/2027");
    private static final Map<String, LocalDate> FECHA_LEIDA = Map.of(
            "W2", LocalDate.of(2026, 12, 3), "W3", LocalDate.of(2026, 12, 3), "W4", LocalDate.of(2026, 12, 3),
            "W7", LocalDate.of(2028, 2, 29));
    private static final Map<String, String> HORA = Map.of(
            "H1", "09:30", "H2", "9:30", "H3", " 9:30 ", "H4", "0:00", "H5", "23:59",
            "H6", "24:00", "H7", "9:60", "H8", "", "H9", "9.30", "H10", "9:5");
    private static final Map<String, LocalTime> HORA_LEIDA = Map.of(
            "H1", LocalTime.of(9, 30), "H2", LocalTime.of(9, 30), "H3", LocalTime.of(9, 30),
            "H4", LocalTime.MIDNIGHT, "H5", LocalTime.of(23, 59));
    private static final Map<String, String> SALA = Map.of("X1", "SALA-RX-1", "X2", " SALA-RX-1 ", "X3", "");

    private VentanaAsignarCita ventana;

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @BeforeEach
    void crearVentana() throws Exception {
        ventana = enHiloFx(() -> {
            VentanaAsignarCita nueva = new VentanaAsignarCita();
            nueva.mostrarSolicitudes(SOLICITUDES);
            return nueva;
        });
    }

    @Nested
    @DisplayName("VD · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VD-EU-01 a VD-EU-15")
        @CsvSource(delimiter = '|', value = {
                "VD-EU-01 | T1 W2 H1 X1 | DATOS",
                "VD-EU-02 | T1 W3 H2 X2 | DATOS",
                "VD-EU-03 | T1 W4 H3 X3 | DATOS",
                "VD-EU-04 | T1 W7 H4 X1 | DATOS",
                "VD-EU-05 | T1 W3 H5 X1 | DATOS",
                "VD-EU-06 | T2 W3 H1 X1 | NULO",
                "VD-EU-07 | T1 W1 H1 X1 | NULO",
                "VD-EU-08 | T1 W5 H1 X1 | NULO",
                "VD-EU-09 (PF-7) | T1 W6 H1 X1 | NULO",
                "VD-EU-10 (PF-7) | T1 W8 H1 X1 | NULO",
                "VD-EU-11 (PF-8) | T1 W3 H6 X1 | NULO",
                "VD-EU-12 | T1 W3 H7 X1 | NULO",
                "VD-EU-13 | T1 W3 H8 X1 | NULO",
                "VD-EU-14 | T1 W3 H9 X1 | NULO",
                "VD-EU-15 | T1 W3 H10 X1 | NULO"})
        void eachUse(String id, String entradas, String esperado) throws Exception {
            comprobar(id, entradas, esperado);
        }
    }

    @Nested
    @DisplayName("VD · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VD-PW-01 a VD-PW-80")
        @CsvFileSource(resources = "/cdu25/vd-pairwise.csv", delimiter = '|')
        void pairwise(String id, String entradas, String esperado) throws Exception {
            comprobar(id, entradas, esperado);
        }
    }

    @Nested
    @DisplayName("VM · Each use")
    class MostrarSolicitudes {

        @Test
        @DisplayName("VM-EU-01: las columnas muestran los datos de cada solicitud, en el orden recibido")
        void columnas() throws Exception {
            List<List<Object>> filas = enHiloFx(() -> List.of(
                    List.of(celda(0, 0), celda(1, 0), celda(2, 0), celda(3, 0)),
                    List.of(celda(0, 1), celda(1, 1), celda(2, 1), celda(3, 1))));

            assertEquals(List.of(List.of("SOL-002", "01234567L", "TAC", "URGENTE"),
                    List.of("SOL-001", "12345678Z", "Radiografía", "ORDINARIO")), filas);
        }

        @Test
        @DisplayName("VM-EU-02: una lista vacía vacía la tabla")
        void listaVacia() throws Exception {
            int filas = enHiloFx(() -> {
                ventana.mostrarSolicitudes(List.of());
                return tabla().getItems().size();
            });
            assertEquals(0, filas);
        }

        @Test
        @DisplayName("VM-EU-03: recargar sustituye las filas y quita la selección (no se cita la de antes)")
        void recargarSustituye() throws Exception {
            DatosAsignacionCita datos = enHiloFx(() -> {
                tabla().getSelectionModel().select(0);
                ventana.mostrarSolicitudes(List.of(SOLICITUDES.get(1)));
                ((TextField) ventana.lookup("#campoHora")).setText("09:30");
                ((DatePicker) ventana.lookup("#campoFecha")).getEditor().setText("03/12/2026");
                return tabla().getItems().size() == 1 ? ventana.obtenerDatos() : null;
            });
            assertNull(datos);
        }
    }

    @Nested
    @DisplayName("VF y VT · Each use: conversor de fecha del DatePicker")
    class ConversorFecha {

        @Test
        @DisplayName("VF-EU-01 a VF-EU-05 y VT-EU-01 a VT-EU-02")
        void conversor() throws Exception {
            List<Object> resultados = enHiloFx(() -> {
                var conversor = ((DatePicker) ventana.lookup("#campoFecha")).getConverter();
                return java.util.Arrays.asList(
                        conversor.fromString(null),                       // VF-EU-01
                        conversor.fromString("   "),                      // VF-EU-02
                        conversor.fromString("3/12/2026"),                // VF-EU-03
                        conversor.fromString(" 03/12/2026 "),             // VF-EU-04
                        conversor.toString(null),                         // VT-EU-01
                        conversor.toString(LocalDate.of(2026, 12, 3)));   // VT-EU-02
            });
            assertEquals(java.util.Arrays.asList(null, null, LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 3),
                    "", "3/12/2026"), resultados);
        }

        @Test
        @DisplayName("VF-EU-05 (PF-7): una fecha imposible no se convierte en otra")
        void fechaImposible() throws Exception {
            String error = enHiloFx(() -> {
                try {
                    ((DatePicker) ventana.lookup("#campoFecha")).getConverter().fromString("31/02/2027");
                    return "aceptada";
                } catch (java.time.format.DateTimeParseException e) {
                    return "rechazada";
                }
            });
            assertEquals("rechazada", error);
        }
    }

    /** Rellena la ventana según los códigos T, W, H y X y comprueba obtenerDatos. */
    private void comprobar(String id, String entradas, String esperado) throws Exception {
        Map<Character, String> v = new java.util.HashMap<>();
        for (String codigo : entradas.trim().split("\\s+")) {
            v.put(codigo.charAt(0), codigo);
        }
        DatosAsignacionCita datos = enHiloFx(() -> {
            if (v.get('T').equals("T1")) {
                tabla().getSelectionModel().select(1);   // SOL-001
            }
            DatePicker fecha = (DatePicker) ventana.lookup("#campoFecha");
            if (v.get('W').equals("W2")) {
                fecha.setValue(LocalDate.of(2026, 12, 3));
            } else {
                fecha.getEditor().setText(TEXTO_FECHA.get(v.get('W')));
            }
            ((TextField) ventana.lookup("#campoHora")).setText(HORA.get(v.get('H')));
            ((TextField) ventana.lookup("#campoSala")).setText(SALA.get(v.get('X')));
            return ventana.obtenerDatos();
        });

        if (esperado.equals("NULO")) {
            assertNull(datos, id);
        } else {
            LocalDateTime fechaHora = FECHA_LEIDA.get(v.get('W')).atTime(HORA_LEIDA.get(v.get('H')));
            assertEquals(new DatosAsignacionCita("SOL-001", fechaHora, SALA.get(v.get('X')).trim()), datos, id);
        }
    }

    private Object celda(int columna, int fila) {
        return tabla().getColumns().get(columna).getCellData(fila);
    }

    @SuppressWarnings("unchecked")
    private TableView<SolicitudPendiente> tabla() {
        return (TableView<SolicitudPendiente>) ventana.lookup("#tablaSolicitudes");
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
