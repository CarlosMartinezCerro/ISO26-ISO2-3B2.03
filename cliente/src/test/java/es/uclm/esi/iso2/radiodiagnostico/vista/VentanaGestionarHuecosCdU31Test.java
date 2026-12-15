package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;

import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaMedico;
import es.uclm.esi.iso2.radiodiagnostico.cita.Hueco;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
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
 * Pruebas de la ventana del CdU31 diseñadas en {@code docs/testing/CdU31-diseno-pruebas.md}
 * (unidades VF, VS, VM y VB). Los diálogos no se prueban porque bloquean hasta que alguien los cierra.
 * Si no hay pantalla los tests se omiten.
 */
@DisplayName("CdU31 · Ventana de gestionar huecos")
class VentanaGestionarHuecosCdU31Test {

    private static final LocalDate DIA = LocalDate.of(2027, 3, 16);
    private static final AgendaMedico AGENDA = new AgendaMedico("00000001R", DIA, LocalTime.of(9, 0),
            LocalTime.of(10, 30), "SALA-1");
    private static final List<Hueco> HUECOS = List.of(
            new Hueco(LocalTime.of(9, 0), LocalTime.of(9, 30), Hueco.OCUPADO, "CITA-1", null),
            new Hueco(LocalTime.of(9, 30), LocalTime.of(10, 0), Hueco.BLOQUEADO, null, "Avería"),
            new Hueco(LocalTime.of(10, 0), LocalTime.of(10, 30), Hueco.LIBRE, null, null));

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @Nested
    @DisplayName("VF · obtenerFecha, DNI y motivo")
    class Campos {

        @ParameterizedTest(name = "{0} · «{1}» → {2}")
        @CsvSource({
                "VF-VL-01, 16/03/2027, 2027-03-16",
                "VF-VL-02, ' 16/03/2027 ', 2027-03-16",
                "VF-VL-03, 29/02/2027, null",
                "VF-VL-04, 29/02/2028, 2028-02-29",
                "VF-VL-05, 2027-03-16, null",
                "VF-VL-06, '', null",
        })
        @DisplayName("VF · fecha dd/mm/aaaa estricta (apartado 4.6)")
        void fecha(String id, String texto, String esperado) throws Exception {
            VentanaGestionarHuecos ventana = enHiloFx(VentanaGestionarHuecos::new);
            LocalDate fecha = enHiloFx(() -> {
                escribir(ventana, "#campoFechaHuecos", texto);
                return ventana.obtenerFecha();
            });
            assertEquals(esperado.equals("null") ? null : LocalDate.parse(esperado), fecha, id);
        }

        @Test
        @DisplayName("VF-EU-01 · el DNI y el motivo se devuelven sin espacios alrededor")
        void textosRecortados() throws Exception {
            VentanaGestionarHuecos ventana = enHiloFx(VentanaGestionarHuecos::new);
            String[] textos = enHiloFx(() -> {
                escribir(ventana, "#campoMedicoHuecos", " 00000001R ");
                escribir(ventana, "#campoMotivoBloqueo", "  Avería  ");
                return new String[] {ventana.obtenerDniMedico(), ventana.obtenerMotivo()};
            });
            assertEquals("00000001R", textos[0]);
            assertEquals("Avería", textos[1]);
        }
    }

    @Nested
    @DisplayName("VS · detalle y hueco seleccionado")
    class Seleccion {

        @ParameterizedTest(name = "{0} · hueco {1} → «{2}»")
        @CsvSource({ "VS-DC-01, 0, Cita CITA-1", "VS-DC-02, 1, Avería", "VS-DC-03, 2, ''" })
        @DisplayName("VS · la columna Detalle muestra la cita, el motivo o nada (apartado 8)")
        void detalle(String id, int indice, String esperado) {
            assertEquals(esperado, VentanaGestionarHuecos.detalle(HUECOS.get(indice)), id);
        }

        @Test
        @DisplayName("VS-EU-01 · sin selección no hay hueco; al seleccionar se devuelve ese hueco")
        void seleccionado() throws Exception {
            VentanaGestionarHuecos ventana = enHiloFx(VentanaGestionarHuecos::new);
            Hueco[] huecos = enHiloFx(() -> {
                ventana.mostrarHuecos(AGENDA, HUECOS);
                Hueco antes = ventana.obtenerHuecoSeleccionado();
                ((TableView<?>) ventana.lookup("#tablaHuecos")).getSelectionModel().select(1);
                return new Hueco[] {antes, ventana.obtenerHuecoSeleccionado()};
            });
            assertEquals(null, huecos[0]);
            assertEquals(HUECOS.get(1), huecos[1]);
        }
    }

    @Nested
    @DisplayName("VM y VB · mostrar, limpiar y botones")
    class MostrarYBotones {

        @Test
        @DisplayName("VM-EU-01 · mostrarHuecos rellena la etiqueta y la tabla y borra el motivo; limpiarHuecos las vacía")
        void mostrarYLimpiar() throws Exception {
            VentanaGestionarHuecos ventana = enHiloFx(VentanaGestionarHuecos::new);
            Object[] mostrado = enHiloFx(() -> {
                escribir(ventana, "#campoMotivoBloqueo", "Avería");
                ventana.mostrarHuecos(AGENDA, HUECOS);
                return new Object[] {((Label) ventana.lookup("#etiquetaAgendaHuecos")).getText(),
                    ((TableView<?>) ventana.lookup("#tablaHuecos")).getItems().size(),
                    ((TextInputControl) ventana.lookup("#campoMotivoBloqueo")).getText()};
            });
            assertEquals("Agenda de 00000001R el 16/03/2027: 09:00-10:30 en SALA-1 (1 de 3 huecos libres).",
                    mostrado[0]);
            assertEquals(3, mostrado[1]);
            assertEquals("", mostrado[2]);

            Object[] limpio = enHiloFx(() -> {
                ventana.limpiarHuecos();
                return new Object[] {((Label) ventana.lookup("#etiquetaAgendaHuecos")).getText(),
                    ((TableView<?>) ventana.lookup("#tablaHuecos")).getItems().size()};
            });
            assertEquals(VentanaGestionarHuecos.SIN_AGENDA, limpio[0]);
            assertEquals(0, limpio[1]);
        }

        @Test
        @DisplayName("VM-DC-01 · mostrarHuecos sin agenda equivale a limpiar")
        void sinAgenda() throws Exception {
            VentanaGestionarHuecos ventana = enHiloFx(VentanaGestionarHuecos::new);
            String texto = enHiloFx(() -> {
                ventana.mostrarHuecos(null, HUECOS);
                return ((Label) ventana.lookup("#etiquetaAgendaHuecos")).getText();
            });
            assertEquals(VentanaGestionarHuecos.SIN_AGENDA, texto);
        }

        @Test
        @DisplayName("VB-EU-01 · cada botón ejecuta su acción")
        void botones() throws Exception {
            VentanaGestionarHuecos ventana = enHiloFx(VentanaGestionarHuecos::new);
            AtomicInteger consultar = new AtomicInteger();
            AtomicInteger bloquear = new AtomicInteger();
            AtomicInteger desbloquear = new AtomicInteger();

            enHiloFx(() -> {
                ventana.alPulsarConsultar(consultar::incrementAndGet);
                ventana.alPulsarBloquear(bloquear::incrementAndGet);
                ventana.alPulsarDesbloquear(desbloquear::incrementAndGet);
                ((Button) ventana.lookup("#botonConsultarHuecos")).fire();
                ((Button) ventana.lookup("#botonBloquearHueco")).fire();
                ((Button) ventana.lookup("#botonBloquearHueco")).fire();
                ((Button) ventana.lookup("#botonDesbloquearHueco")).fire();
                return null;
            });

            assertEquals(1, consultar.get());
            assertEquals(2, bloquear.get());
            assertEquals(1, desbloquear.get());
        }
    }

    private static void escribir(VentanaGestionarHuecos ventana, String id, String texto) {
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
