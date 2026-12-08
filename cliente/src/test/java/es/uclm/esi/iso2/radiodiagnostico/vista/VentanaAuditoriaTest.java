package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.auditoria.EventoAuditoriaCliente;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.PaginaAuditoriaCliente;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("CdU35 · VentanaAuditoria")
class VentanaAuditoriaTest {
    private VentanaAuditoria ventana;
    private Stage stage;

    @BeforeAll static void iniciarFx() { JavaFxEnTests.arrancarOOmitir(); }
    @BeforeEach void preparar() throws Exception {
        enHiloFx(() -> {
            ventana = new VentanaAuditoria();
            stage = new Stage();
            stage.setScene(new Scene(ventana, 1000, 600));
            stage.show();
            return null;
        });
    }
    @AfterEach void cerrar() throws Exception {
        enHiloFx(() -> { if (stage != null) stage.close(); return null; });
    }

    @Test
    @DisplayName("VA-EU-01: muestra las columnas y una página de eventos")
    void paginaEnTabla() throws Exception {
        enHiloFx(() -> {
            EventoAuditoriaCliente evento = new EventoAuditoriaCliente("e1", "o1", Instant.EPOCH,
                    null, null, "CONSULTAR", "CITA", "cita-1", "EXITOSA", "detalle");
            ventana.mostrarPagina(new PaginaAuditoriaCliente(List.of(evento), 26, 0, 25));

            assertEquals(List.of("Fecha", "Actor", "Rol", "Acción", "Recurso", "ID recurso", "Resultado", "Detalle"),
                    ventana.tabla().getColumns().stream().map(c -> c.getText()).toList());
            assertEquals(1, ventana.tabla().getItems().size());
            assertEquals("Página 1 de 2 · 26 eventos", ventana.etiquetaPagina().getText());
            assertTrue(ventana.botonAnterior().isDisable());
            assertFalse(ventana.botonSiguiente().isDisable());
            return null;
        });
    }

    @Test
    @DisplayName("VA-VL-01: valida y limpia los filtros de fecha")
    void filtrosParseados() throws Exception {
        enHiloFx(() -> {
            ((TextField) ventana.lookup("#auditoriaDesde")).setText("2026-12-01T10:00:00Z");
            ((TextField) ventana.lookup("#auditoriaHasta")).setText("2026-12-01T11:00:00Z");
            ((TextField) ventana.lookup("#auditoriaActor")).setText(" admin ");
            ((ComboBox<String>) ventana.lookup("#auditoriaAccion")).setValue("CONSULTAR");
            var filtros = ventana.filtros(0, 25);
            assertEquals(Instant.parse("2026-12-01T10:00:00Z"), filtros.desde());
            assertEquals("admin", filtros.actor());
            assertEquals("CONSULTAR", filtros.accion());
            return null;
        });
    }

    @Test
    @DisplayName("VA-EU-02: ofrece filtros que coinciden con las acciones y recursos auditados")
    void filtrosIncluyenAccionesYRecursosRegistrados() throws Exception {
        enHiloFx(() -> {
            @SuppressWarnings("unchecked") ComboBox<String> acciones = (ComboBox<String>) ventana.lookup("#auditoriaAccion");
            @SuppressWarnings("unchecked") ComboBox<String> recursos = (ComboBox<String>) ventana.lookup("#auditoriaRecurso");
            assertTrue(acciones.getItems().contains("REGISTRAR_REALIZACION_PRUEBA"));
            assertTrue(acciones.getItems().contains("CANCELAR_REPETICION_SEGUIMIENTO"));
            assertTrue(acciones.getItems().contains("SOLICITAR_PRUEBA"));
            assertTrue(acciones.getItems().contains("CONSULTAR_AUDITORIA"));
            assertTrue(acciones.getItems().contains("CONSULTAR_CITAS"));
            assertTrue(acciones.getItems().contains("DEFINIR_AGENDA"));
            assertTrue(acciones.getItems().contains("CERRAR_AGENDA"));
            assertTrue(recursos.getItems().contains("AGENDA"));
            assertTrue(recursos.getItems().contains("SEGUIMIENTO"));
            assertTrue(recursos.getItems().contains("NOTIFICACION"));
            return null;
        });
    }

    @Test
    @DisplayName("VA-EU-03: bloquea envios duplicados mientras consulta")
    void estadoDeCargaDeshabilitaAcciones() throws Exception {
        enHiloFx(() -> {
            ventana.mostrarCargando(true);
            assertTrue(ventana.botonConsultar().isDisable());
            assertTrue(ventana.botonAnterior().isDisable());
            assertTrue(ventana.botonSiguiente().isDisable());
            assertEquals("Consultando...", ventana.etiquetaPagina().getText());

            ventana.mostrarCargando(false);

            assertFalse(ventana.botonConsultar().isDisable());
            return null;
        });
    }

    @Test
    @DisplayName("VA-CE-01: una página vacía deshabilita la navegación")
    void paginaVacia() throws Exception {
        enHiloFx(() -> {
            ventana.mostrarPagina(new PaginaAuditoriaCliente(List.of(), 0, 0, 25));
            assertTrue(ventana.botonAnterior().isDisable());
            assertTrue(ventana.botonSiguiente().isDisable());
            assertEquals(0, ventana.tabla().getItems().size());
            return null;
        });
    }

    private static <T> T enHiloFx(Supplier<T> accion) throws Exception {
        CompletableFuture<T> resultado = new CompletableFuture<>();
        Platform.runLater(() -> {
            try { resultado.complete(accion.get()); }
            catch (RuntimeException | AssertionError e) { resultado.completeExceptionally(e); }
        });
        return resultado.get(10, TimeUnit.SECONDS);
    }
}
