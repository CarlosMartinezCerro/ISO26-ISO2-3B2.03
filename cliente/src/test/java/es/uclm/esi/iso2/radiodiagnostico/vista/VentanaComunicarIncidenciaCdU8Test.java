package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;

import es.uclm.esi.iso2.radiodiagnostico.incidencia.DatosIncidencia;
import es.uclm.esi.iso2.radiodiagnostico.incidencia.Incidencia;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableView;
import javafx.scene.control.TextInputControl;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas de la ventana del CdU8 diseñadas en {@code docs/testing/CdU8-diseno-pruebas.md}
 * (unidades VD, VM y VB). Los diálogos no se prueban porque bloquean hasta que alguien los cierra.
 * Si no hay pantalla (por ejemplo en el CI) los tests se omiten.
 */
@DisplayName("CdU8 · Ventana de comunicar incidencia")
class VentanaComunicarIncidenciaCdU8Test {

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @Nested
    @DisplayName("VD · obtenerDatos: each use y MC/DC")
    class Datos {

        @ParameterizedTest(name = "{0} · vacío: {1} → {2}")
        @CsvSource({
                "VD-EU-01, ninguno, completo",
                "VD-EU-02, cita, sin-cita",    // la cita es opcional: se devuelve null
                "VD-MC-01, dni, null",
                "VD-MC-02, tipo, null",
                "VD-MC-03, descripcion, null",
        })
        @DisplayName("VD · DNI, tipo y descripción obligatorios; cita opcional (apartado 9)")
        void datos(String id, String vacio, String esperado) throws Exception {
            VentanaComunicarIncidencia ventana = enHiloFx(VentanaComunicarIncidencia::new);
            DatosIncidencia datos = enHiloFx(() -> {
                escribir(ventana, "#campoDniIncidencia", vacio.equals("dni") ? "  " : " 12345678Z ");
                tipo(ventana, vacio.equals("tipo") ? null : "CITA");
                escribir(ventana, "#campoDescripcionIncidencia", vacio.equals("descripcion") ? "\t" : " Texto ");
                escribir(ventana, "#campoCitaIncidencia", vacio.equals("cita") ? " " : " CITA-1 ");
                return ventana.obtenerDatos();
            });
            DatosIncidencia esperados = switch (esperado) {
                case "completo" -> new DatosIncidencia("12345678Z", "CITA", "Texto", "CITA-1");
                case "sin-cita" -> new DatosIncidencia("12345678Z", "CITA", "Texto", null);
                default -> null;
            };
            assertEquals(esperados, datos, id);
        }
    }

    @Nested
    @DisplayName("VM y VB · mostrar, limpiar y botones")
    class MostrarYBotones {

        @Test
        @DisplayName("VM-EU-01 · mostrarIncidencias llena la tabla y limpiarFormulario vacía descripción, cita y tipo")
        void mostrarYLimpiar() throws Exception {
            VentanaComunicarIncidencia ventana = enHiloFx(VentanaComunicarIncidencia::new);
            Incidencia incidencia = new Incidencia("INC-1", "12345678Z", "OTRA", "Texto", null,
                    LocalDateTime.of(2027, 3, 15, 10, 0), "ABIERTA");

            Object[] r = enHiloFx(() -> {
                ventana.mostrarIncidencias(List.of(incidencia));
                int filas = ((TableView<?>) ventana.lookup("#tablaIncidencias")).getItems().size();
                escribir(ventana, "#campoDniIncidencia", "12345678Z");
                escribir(ventana, "#campoDescripcionIncidencia", "Texto");
                escribir(ventana, "#campoCitaIncidencia", "CITA-1");
                tipo(ventana, "CITA");
                ventana.limpiarFormulario();
                ventana.mostrarIncidencias(null);
                return new Object[] {filas,
                    ((TableView<?>) ventana.lookup("#tablaIncidencias")).getItems().size(),
                    ((TextInputControl) ventana.lookup("#campoDescripcionIncidencia")).getText(),
                    ((TextInputControl) ventana.lookup("#campoCitaIncidencia")).getText(),
                    ((ComboBox<?>) ventana.lookup("#comboTipoIncidencia")).getValue(),
                    ventana.obtenerDni()};
            });
            assertEquals(1, r[0]);
            assertEquals(0, r[1], "null deja la tabla vacía");
            assertEquals("", r[2]);
            assertEquals("", r[3]);
            assertEquals(null, r[4]);
            assertEquals("12345678Z", r[5], "el DNI se mantiene");
        }

        @Test
        @DisplayName("VB-EU-01 · cada botón ejecuta su acción")
        void botones() throws Exception {
            VentanaComunicarIncidencia ventana = enHiloFx(VentanaComunicarIncidencia::new);
            AtomicInteger enviar = new AtomicInteger();
            AtomicInteger consultar = new AtomicInteger();
            enHiloFx(() -> {
                ventana.alPulsarEnviar(enviar::incrementAndGet);
                ventana.alPulsarConsultar(consultar::incrementAndGet);
                ((Button) ventana.lookup("#botonEnviarIncidencia")).fire();
                ((Button) ventana.lookup("#botonConsultarIncidencias")).fire();
                ((Button) ventana.lookup("#botonConsultarIncidencias")).fire();
                return null;
            });
            assertEquals(1, enviar.get());
            assertEquals(2, consultar.get());
        }
    }

    private static void escribir(VentanaComunicarIncidencia ventana, String id, String texto) {
        ((TextInputControl) ventana.lookup(id)).setText(texto);
    }

    @SuppressWarnings("unchecked")
    private static void tipo(VentanaComunicarIncidencia ventana, String valor) {
        ((ComboBox<String>) ventana.lookup("#comboTipoIncidencia")).setValue(valor);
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
