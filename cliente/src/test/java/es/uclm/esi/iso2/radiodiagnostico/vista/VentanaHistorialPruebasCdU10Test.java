package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.informe.PruebaHistorica;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas de la ventana del CdU10 (unidades VD, VP, VL, VE, VF y VB de
 * {@code docs/testing/CdU10-diseno-pruebas.md}, apartado 4.6). Los diálogos no se prueban porque
 * bloquean hasta que alguien los cierra. Si no hay pantalla (por ejemplo en el CI) se omiten.
 */
@DisplayName("CdU10 · Ventana del historial (diseño de pruebas)")
class VentanaHistorialPruebasCdU10Test {

    private static final PruebaHistorica REALIZADA = new PruebaHistorica("IMG-001", "12345678Z", "TAC",
            "REALIZADA", "INF-10", "PACS-1", LocalDateTime.of(2026, 5, 10, 10, 0));
    private static final PruebaHistorica SOLICITADA = new PruebaHistorica("SOL-001", "12345678Z",
            "Resonancia magnética", "PENDIENTE", "-", "-", null);

    private VentanaHistorialPruebas ventana;

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @BeforeEach
    void crearVentana() throws Exception {
        ventana = enHiloFx(VentanaHistorialPruebas::new);
    }
    @Nested
    @DisplayName("VD, VP, VL, VE, VF y VB · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0} · [{1}] → [{2}]")
        @CsvSource({
            "VD-EU-01, '12345678Z',    '12345678Z'",
            "VD-EU-02, '  12345678Z ', '12345678Z'",
            "VD-EU-03, '',             ''",
            "VD-EU-04, '  ',           ''"
        })
        @DisplayName("VD · Lee el DNI sin los espacios de los extremos")
        void obtenerDni(String id, String escrito, String esperado) throws Exception {
            String texto = escrito == null ? "" : escrito;
            String dni = enHiloFx(() -> {
                campoDni().setText(texto);
                return ventana.obtenerDniPaciente();
            });

            assertEquals(esperado == null ? "" : esperado, dni);
        }

        @Test
        @DisplayName("VP-EU-01 · Sin pruebas vacía la tabla aunque antes tuviera datos")
        void mostrarListaVacia() throws Exception {
            boolean vacia = enHiloFx(() -> {
                ventana.mostrarPruebas(List.of(REALIZADA));
                ventana.mostrarPruebas(List.of());
                return tabla().getItems().isEmpty();
            });

            assertTrue(vacia);
        }

        @Test
        @DisplayName("VP-EU-02 · Con una prueba la tabla tiene una fila")
        void mostrarUna() throws Exception {
            List<?> filas = enHiloFx(() -> {
                ventana.mostrarPruebas(List.of(REALIZADA));
                return List.copyOf(tabla().getItems());
            });

            assertEquals(List.of(REALIZADA), filas);
        }

        @Test
        @DisplayName("VP-EU-03 · Con dos pruebas respeta el orden que llega del servidor")
        void mostrarDos() throws Exception {
            List<?> filas = enHiloFx(() -> {
                ventana.mostrarPruebas(List.of(REALIZADA, SOLICITADA));
                return List.copyOf(tabla().getItems());
            });

            assertEquals(List.of(REALIZADA, SOLICITADA), filas);
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource({"VL-EU-01, true", "VL-EU-02, false"})
        @DisplayName("VL · Limpiar deja el DNI y la tabla vacíos")
        void limpiar(String id, boolean conDatos) throws Exception {
            boolean vacia = enHiloFx(() -> {
                if (conDatos) {
                    campoDni().setText("12345678Z");
                    ventana.mostrarPruebas(List.of(REALIZADA));
                }
                ventana.limpiar();
                return ventana.obtenerDniPaciente().isEmpty() && tabla().getItems().isEmpty();
            });

            assertTrue(vacia);
        }

        @ParameterizedTest(name = "{0} · [{1}] → {2}")
        @CsvSource({
            "VE-EU-02, '',        -",
            "VE-EU-03, ' ',       -",
            "VE-EU-04, A,         A",
            "VE-EU-05, REALIZADA, Realizada",
            "VE-EU-06, PENDIENTE, Pendiente",
            "VE-EU-07, CITADA,    Citada"
        })
        @DisplayName("VE · Texto legible de los estados")
        void textoEstado(String id, String estado, String esperado) {
            assertEquals(esperado, VentanaHistorialPruebas.textoEstado(estado == null ? "" : estado));
        }

        @Test
        @DisplayName("VE-EU-01 · Un estado ausente se muestra como guion")
        void textoEstadoNulo() {
            assertEquals(VentanaHistorialPruebas.SIN_DATO, VentanaHistorialPruebas.textoEstado(null));
        }

        @Test
        @DisplayName("VF-EU-01 a 03 · Fecha y hora como dd/MM/yyyy HH:mm y «Pendiente» si no hay")
        void fecha() {
            assertEquals("Pendiente", VentanaHistorialPruebas.fecha(null));
            assertEquals("10/05/2026 10:00", VentanaHistorialPruebas.fecha(LocalDateTime.of(2026, 5, 10, 10, 0)));
            assertEquals("01/01/2027 00:00", VentanaHistorialPruebas.fecha(LocalDateTime.of(2027, 1, 1, 0, 0)));
        }

        @Test
        @DisplayName("VB-EU-01 · Al pulsar «Consultar historial» se ejecuta la acción una vez")
        void botonConsultar() throws Exception {
            AtomicInteger pulsaciones = new AtomicInteger();

            enHiloFx(() -> {
                ventana.alPulsarBuscar(pulsaciones::incrementAndGet);
                ((Button) ventana.lookup("#botonConsultarHistorial")).fire();
                return null;
            });

            assertEquals(1, pulsaciones.get());
        }
    }

    // ---------------------------------------------------------------- Auxiliares
    private TextField campoDni() {
        return (TextField) ventana.lookup("#campoDniHistorial");
    }

    private TableView<?> tabla() {
        return (TableView<?>) ventana.lookup("#tablaHistorial");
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
