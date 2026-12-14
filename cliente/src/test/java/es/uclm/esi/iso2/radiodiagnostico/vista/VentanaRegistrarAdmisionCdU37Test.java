package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;

import es.uclm.esi.iso2.radiodiagnostico.admision.Admision;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextInputControl;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas de la ventana del CdU37 diseñadas en {@code docs/testing/CdU37-diseno-pruebas.md}
 * (unidades VF, VM y VB). Los diálogos no se prueban porque bloquean hasta que alguien los cierra.
 * Si no hay pantalla los tests se omiten.
 */
@DisplayName("CdU37 · Ventana de registrar admisión")
class VentanaRegistrarAdmisionCdU37Test {

    private static final LocalDate DIA = LocalDate.of(2027, 3, 15);
    private static final Admision ADMISION = new Admision("CITA-1", "12345678Z", "Radiografía", "SALA-1",
            LocalDateTime.of(2027, 3, 15, 10, 0), LocalDateTime.of(2027, 3, 15, 9, 30), "EP-1");

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @Nested
    @DisplayName("VF · campos")
    class Campos {

        @ParameterizedTest(name = "{0} · «{1}» → {2}")
        @CsvSource({
                "VF-VL-01, 15/03/2027, 2027-03-15",
                "VF-VL-02, ' 15/03/2027 ', 2027-03-15",
                "VF-VL-03, 29/02/2027, null",
                "VF-VL-04, 29/02/2028, 2028-02-29",
                "VF-VL-05, 2027-03-15, null",
                "VF-VL-06, '', null",
        })
        @DisplayName("VF · fecha dd/mm/aaaa estricta")
        void fecha(String id, String texto, String esperado) throws Exception {
            VentanaRegistrarAdmision ventana = enHiloFx(VentanaRegistrarAdmision::new);
            LocalDate fecha = enHiloFx(() -> {
                escribir(ventana, "#campoFechaAdmisiones", texto);
                return ventana.obtenerFecha();
            });
            assertEquals(esperado.equals("null") ? null : LocalDate.parse(esperado), fecha, id);
        }

        @Test
        @DisplayName("VF-EU-01 · la cita y el DNI se devuelven sin espacios alrededor; la fecha empieza en hoy")
        void textosYFechaInicial() throws Exception {
            VentanaRegistrarAdmision ventana = enHiloFx(VentanaRegistrarAdmision::new);
            Object[] valores = enHiloFx(() -> {
                LocalDate inicial = ventana.obtenerFecha();
                escribir(ventana, "#campoCitaAdmision", " CITA-1 ");
                escribir(ventana, "#campoDniAdmision", "  12345678Z ");
                return new Object[] {inicial, ventana.obtenerIdCita(), ventana.obtenerDniPaciente()};
            });
            assertEquals(LocalDate.now(), valores[0]);
            assertEquals("CITA-1", valores[1]);
            assertEquals("12345678Z", valores[2]);
        }
    }

    @Nested
    @DisplayName("VM y VB · mostrar, limpiar y botones")
    class MostrarYBotones {

        @ParameterizedTest(name = "{0} · {1} admisiones → «{2}»")
        @CsvSource({
                "VM-VL-01, 0, 0 admisiones el 15/03/2027.",
                "VM-VL-02, 1, 1 admisión el 15/03/2027.",
                "VM-VL-03, 2, 2 admisiones el 15/03/2027.",
        })
        @DisplayName("VM-VL · mostrarAdmisiones rellena la etiqueta, la tabla y la fecha")
        void mostrar(String id, int cuantas, String esperado) throws Exception {
            VentanaRegistrarAdmision ventana = enHiloFx(VentanaRegistrarAdmision::new);
            Object[] mostrado = enHiloFx(() -> {
                ventana.mostrarAdmisiones(DIA, java.util.Collections.nCopies(cuantas, ADMISION));
                return new Object[] {((Label) ventana.lookup("#etiquetaDiaAdmisiones")).getText(),
                    ((TableView<?>) ventana.lookup("#tablaAdmisiones")).getItems().size(),
                    ventana.obtenerFecha()};
            });
            assertEquals(esperado, mostrado[0], id);
            assertEquals(cuantas, mostrado[1], id);
            assertEquals(DIA, mostrado[2], id);
        }

        @Test
        @DisplayName("VM-DC-01 · mostrarAdmisiones con lista null equivale a una lista vacía")
        void listaNull() throws Exception {
            VentanaRegistrarAdmision ventana = enHiloFx(VentanaRegistrarAdmision::new);
            Integer filas = enHiloFx(() -> {
                ventana.mostrarAdmisiones(DIA, null);
                return ((TableView<?>) ventana.lookup("#tablaAdmisiones")).getItems().size();
            });
            assertEquals(0, filas);
        }

        @Test
        @DisplayName("VM-EU-01 · limpiarFormulario vacía la cita y el DNI pero no la fecha")
        void limpiar() throws Exception {
            VentanaRegistrarAdmision ventana = enHiloFx(VentanaRegistrarAdmision::new);
            Object[] valores = enHiloFx(() -> {
                escribir(ventana, "#campoCitaAdmision", "CITA-1");
                escribir(ventana, "#campoDniAdmision", "12345678Z");
                escribir(ventana, "#campoFechaAdmisiones", "15/03/2027");
                ventana.limpiarFormulario();
                return new Object[] {ventana.obtenerIdCita(), ventana.obtenerDniPaciente(), ventana.obtenerFecha()};
            });
            assertEquals("", valores[0]);
            assertEquals("", valores[1]);
            assertEquals(DIA, valores[2]);
        }

        @Test
        @DisplayName("VB-EU-01 · cada botón ejecuta su acción")
        void botones() throws Exception {
            VentanaRegistrarAdmision ventana = enHiloFx(VentanaRegistrarAdmision::new);
            AtomicInteger registrar = new AtomicInteger();
            AtomicInteger consultar = new AtomicInteger();
            enHiloFx(() -> {
                ventana.alPulsarRegistrar(registrar::incrementAndGet);
                ventana.alPulsarConsultar(consultar::incrementAndGet);
                ((Button) ventana.lookup("#botonRegistrarAdmision")).fire();
                ((Button) ventana.lookup("#botonRegistrarAdmision")).fire();
                ((Button) ventana.lookup("#botonConsultarAdmisiones")).fire();
                return null;
            });
            assertEquals(2, registrar.get());
            assertEquals(1, consultar.get());
        }
    }

    private static void escribir(VentanaRegistrarAdmision ventana, String id, String texto) {
        ((TextInputControl) ventana.lookup(id)).setText(texto);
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
