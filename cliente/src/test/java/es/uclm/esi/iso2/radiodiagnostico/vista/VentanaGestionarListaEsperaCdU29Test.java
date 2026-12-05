package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ResumenSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.TipoSolicitud;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.control.Button;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("CdU29 · VentanaGestionarListaEspera")
class VentanaGestionarListaEsperaCdU29Test {
    @BeforeAll static void arrancar() { JavaFxEnTests.arrancarOOmitir(); }

    @Test
    @DisplayName("VG-EU-01 · tabla, combo y estado del botón")
    void ventana() throws Exception {
        VentanaGestionarListaEspera ventana = enHiloFx(VentanaGestionarListaEspera::new);
        enHiloFx(() -> {
            ventana.mostrarSolicitudes(List.of(
                    new ResumenSolicitud(TipoSolicitud.DIAGNOSTICA, "SOL-1", "12345678Z",
                            "TAC", PrioridadSolicitud.URGENTE)));
            ventana.mostrarPrioridad(PrioridadSolicitud.URGENTE);
            return null;
        });
        assertEquals(1, enHiloFx(() ->
                ventana.lookup("#tablaResumen") instanceof javafx.scene.control.TableView<?> tabla
                        ? tabla.getItems().size() : -1));
        assertEquals(PrioridadSolicitud.URGENTE,
                enHiloFx(ventana::obtenerPrioridadSeleccionada));
        Button boton = enHiloFx(() ->
                (Button) ventana.lookup("#botonActualizar"));
        AtomicBoolean pulsado = new AtomicBoolean();
        enHiloFx(() -> {
            ventana.alPulsarActualizar(() -> pulsado.set(true));
            boton.fire();
            return null;
        });
        assertTrue(pulsado.get());

        enHiloFx(() -> {
            ventana.establecerEnviando(true);
            return null;
        });
        assertTrue(enHiloFx(() -> boton.isDisabled()));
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
