package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.prueba.PrioridadSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.RepeticionSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.SeguimientoPeriodico;
import java.time.LocalDate;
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
 * Pruebas de la ventana del CdU11 (unidades VD, VS, VL, VE, VF y VB de
 * {@code docs/testing/CdU11-diseno-pruebas.md}, apartado 4.7). Los diálogos no se prueban porque
 * bloquean hasta que alguien los cierra. Si no hay pantalla (por ejemplo en el CI) se omiten.
 */
@DisplayName("CdU11 · Ventana de la consulta (diseño de pruebas)")
class VentanaConsultarSeguimientosCdU11Test {

    private static final RepeticionSeguimiento R1 = new RepeticionSeguimiento("SEG-1-1", "SEG-1", 1,
            LocalDate.of(2027, 1, 31), "CITADA");
    private static final RepeticionSeguimiento R2 = new RepeticionSeguimiento("SEG-1-2", "SEG-1", 2,
            LocalDate.of(2027, 2, 28), "PENDIENTE_CITA");
    private static final RepeticionSeguimiento OTRA = new RepeticionSeguimiento("SEG-2-1", "SEG-2", 1,
            LocalDate.of(2027, 1, 1), "PENDIENTE_CITA");
    private static final SeguimientoPeriodico PRIMERO = seguimiento("SEG-1", List.of(R1, R2));
    private static final SeguimientoPeriodico SEGUNDO = seguimiento("SEG-2", List.of(OTRA));

    private VentanaConsultarSeguimientos ventana;

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @BeforeEach
    void crearVentana() throws Exception {
        ventana = enHiloFx(VentanaConsultarSeguimientos::new);
    }
    @Nested
    @DisplayName("VD, VS, VL, VE, VF y VB · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0} · [{1}] → [{2}]")
        @CsvSource({
            "VD-EU-01, '12345678Z',      '12345678Z'",
            "VD-EU-02, '  12345678Z ',   '12345678Z'",
            "VD-EU-03, '',               ''",
            "VD-EU-04, '  ',             ''"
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
        @DisplayName("VS-EU-01 · Sin seguimientos vacía las dos tablas (aunque antes tuvieran datos)")
        void mostrarListaVacia() throws Exception {
            boolean vacias = enHiloFx(() -> {
                ventana.mostrarSeguimientos(List.of(PRIMERO));
                ventana.mostrarSeguimientos(List.of());
                return tabla("#tablaSeguimientos").getItems().isEmpty()
                        && tabla("#tablaRepeticiones").getItems().isEmpty();
            });

            assertTrue(vacias);
        }

        @Test
        @DisplayName("VS-EU-02 · Con un seguimiento lo selecciona y enseña sus repeticiones")
        void mostrarUno() throws Exception {
            List<?> repeticiones = enHiloFx(() -> {
                ventana.mostrarSeguimientos(List.of(PRIMERO));
                return List.copyOf(tabla("#tablaRepeticiones").getItems());
            });
            int filas = enHiloFx(() -> tabla("#tablaSeguimientos").getItems().size());

            assertEquals(1, filas);
            assertEquals(List.of(R1, R2), repeticiones);
        }

        @Test
        @DisplayName("VS-EU-03 · Con dos selecciona el primero y enseña sus repeticiones, no las del otro")
        void mostrarDos() throws Exception {
            Object seleccionado = enHiloFx(() -> {
                ventana.mostrarSeguimientos(List.of(PRIMERO, SEGUNDO));
                return tabla("#tablaSeguimientos").getSelectionModel().getSelectedItem();
            });
            List<?> repeticiones = enHiloFx(() -> List.copyOf(tabla("#tablaRepeticiones").getItems()));

            assertEquals(PRIMERO, seleccionado);
            assertEquals(List.of(R1, R2), repeticiones);
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource({"VL-EU-01, true", "VL-EU-02, false"})
        @DisplayName("VL · Limpiar deja el DNI y las dos tablas vacíos")
        void limpiar(String id, boolean conDatos) throws Exception {
            boolean vacia = enHiloFx(() -> {
                if (conDatos) {
                    campoDni().setText("12345678Z");
                    ventana.mostrarSeguimientos(List.of(PRIMERO));
                }
                ventana.limpiar();
                return ventana.obtenerDniPaciente().isEmpty()
                        && tabla("#tablaSeguimientos").getItems().isEmpty()
                        && tabla("#tablaRepeticiones").getItems().isEmpty();
            });

            assertTrue(vacia);
        }

        @ParameterizedTest(name = "{0} · [{1}] → {2}")
        @CsvSource({
            "VE-EU-02, '',             -",
            "VE-EU-03, ' ',            -",
            "VE-EU-04, A,              A",
            "VE-EU-05, EN_CURSO,       En curso",
            "VE-EU-06, FINALIZADO,     Finalizado",
            "VE-EU-07, PENDIENTE_CITA, Pendiente cita",
            "VE-EU-08, CITADA,         Citada",
            "VE-EU-09, URGENTE,        Urgente"
        })
        @DisplayName("VE · Texto legible de estados y prioridades")
        void textoEstado(String id, String estado, String esperado) {
            assertEquals(esperado, VentanaConsultarSeguimientos.textoEstado(estado == null ? "" : estado));
        }

        @Test
        @DisplayName("VE-EU-01 · Un estado ausente se muestra como guion")
        void textoEstadoNulo() {
            assertEquals(VentanaConsultarSeguimientos.SIN_FECHA, VentanaConsultarSeguimientos.textoEstado(null));
        }

        @Test
        @DisplayName("VF-EU-01 a 03 · Fechas como dd/MM/yyyy y guion si no hay")
        void fecha() {
            assertEquals("-", VentanaConsultarSeguimientos.fecha(null));
            assertEquals("04/12/2026", VentanaConsultarSeguimientos.fecha(LocalDate.of(2026, 12, 4)));
            assertEquals("01/01/2027", VentanaConsultarSeguimientos.fecha(LocalDate.of(2027, 1, 1)));
        }

        @Test
        @DisplayName("VB-EU-01 · Al pulsar «Consultar» se ejecuta la acción una vez")
        void botonConsultar() throws Exception {
            AtomicInteger pulsaciones = new AtomicInteger();

            enHiloFx(() -> {
                ventana.alPulsarConsultar(pulsaciones::incrementAndGet);
                ((Button) ventana.lookup("#botonConsultarSeguimientos")).fire();
                return null;
            });

            assertEquals(1, pulsaciones.get());
        }
    }

    // ---------------------------------------------------------------- Auxiliares
    private static SeguimientoPeriodico seguimiento(String id, List<RepeticionSeguimiento> repeticiones) {
        return new SeguimientoPeriodico(id, "12345678Z", "00000001R", "TAC", "Indicación ficticia",
                PrioridadSeguimiento.URGENTE, "Cada 4 semanas", repeticiones.get(0).fechaPrevista(),
                repeticiones.get(repeticiones.size() - 1).fechaPrevista(), repeticiones.size(), 0,
                repeticiones.get(0).fechaPrevista(), "EN_CURSO", repeticiones);
    }

    private TextField campoDni() {
        return (TextField) ventana.lookup("#campoDniSeguimiento");
    }

    private TableView<?> tabla(String id) {
        return (TableView<?>) ventana.lookup(id);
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
