package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosReprogramacionCita;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Prueba la tabla y la lectura del formulario del CdU26. Los diálogos (mostrarExito/mostrarError)
 * no se prueban porque bloquean hasta que alguien los cierra.
 * Si no hay pantalla (por ejemplo en un CI sin entorno gráfico) los tests se omiten.
 */
class VentanaReprogramarCitaTest {

    private static final LocalDate FECHA = LocalDate.of(2026, 12, 1);
    private static final CitaPaciente CITA = new CitaPaciente("CITA-SOL-001", "SOL-001", "FICTICIO-001",
            "Radiografía", LocalDateTime.of(2026, 11, 18, 9, 30), "SALA-RX-1", "CONFIRMADA");

    private VentanaReprogramarCita ventana;

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @BeforeEach
    void crearVentana() throws Exception {
        ventana = enHiloFx(() -> {
            VentanaReprogramarCita nueva = new VentanaReprogramarCita();
            nueva.mostrarCitas(List.of(CITA));
            return nueva;
        });
    }

    @Test
    void muestraFechaSalaYEstadoActuales() throws Exception {
        List<Object> fila = enHiloFx(() -> tabla().getColumns().stream()
                .<Object>map(columna -> columna.getCellData(CITA))
                .toList());

        assertEquals(List.of("CITA-SOL-001", "FICTICIO-001", "Radiografía",
                "18/11/2026 09:30", "SALA-RX-1", "CONFIRMADA"), fila);
    }

    @Test
    void leeElTextoDeBusqueda() throws Exception {
        String texto = enHiloFx(() -> {
            ((TextField) ventana.lookup("#campoBusqueda")).setText(" FICTICIO-001 ");
            return ventana.obtenerTextoBusqueda();
        });

        assertEquals("FICTICIO-001", texto);
    }

    @Test
    void obtenerDatosLeeLaCitaSeleccionadaYElFormulario() throws Exception {
        assertEquals(new DatosReprogramacionCita("CITA-SOL-001", FECHA.atTime(9, 30), "Avería"),
                datos(true, FECHA, " 9:30 ", " Avería "));
    }

    @Test
    void leeLaFechaEscritaAManoAunqueNoSeHayaPulsadoIntro() throws Exception {
        DatosReprogramacionCita datos = enHiloFx(() -> {
            rellenar(true, null, "10:00", "Avería");
            DatePicker campoFecha = (DatePicker) ventana.lookup("#campoFecha");
            campoFecha.getEditor().setText(campoFecha.getConverter().toString(FECHA));
            return ventana.obtenerDatos();
        });

        assertEquals(FECHA.atTime(10, 0), datos.nuevaFechaHora());
    }

    @Test
    void conFechaEscritaMalDevuelveNulo() throws Exception {
        DatosReprogramacionCita datos = enHiloFx(() -> {
            rellenar(true, null, "10:00", "Avería");
            ((DatePicker) ventana.lookup("#campoFecha")).getEditor().setText("mañana");
            return ventana.obtenerDatos();
        });

        assertNull(datos);
    }

    @Test
    void conAlgunCampoVacioOMalEscritoDevuelveNulo() throws Exception {
        assertNull(datos(false, FECHA, "09:30", "Avería"));
        assertNull(datos(true, null, "09:30", "Avería"));
        assertNull(datos(true, FECHA, "", "Avería"));
        assertNull(datos(true, FECHA, "9 y media", "Avería"));
        assertNull(datos(true, FECHA, "09:30", " "));
    }

    @Test
    void losBotonesEIntroEjecutanLasAccionesDelControlador() throws Exception {
        AtomicInteger buscar = new AtomicInteger();
        AtomicInteger reprogramar = new AtomicInteger();

        enHiloFx(() -> {
            ventana.alPulsarBuscar(buscar::incrementAndGet);
            ventana.alPulsarReprogramar(reprogramar::incrementAndGet);
            ((Button) ventana.lookup("#botonBuscar")).fire();
            ventana.lookup("#campoBusqueda").fireEvent(new ActionEvent());
            ((Button) ventana.lookup("#botonReprogramar")).fire();
            return null;
        });

        assertEquals(2, buscar.get());
        assertEquals(1, reprogramar.get());
    }

    private DatosReprogramacionCita datos(boolean seleccionar, LocalDate fecha, String hora, String motivo)
            throws Exception {
        return enHiloFx(() -> {
            rellenar(seleccionar, fecha, hora, motivo);
            return ventana.obtenerDatos();
        });
    }

    private void rellenar(boolean seleccionar, LocalDate fecha, String hora, String motivo) {
        tabla().getSelectionModel().clearSelection();
        if (seleccionar) {
            tabla().getSelectionModel().select(0);
        }
        ((DatePicker) ventana.lookup("#campoFecha")).setValue(fecha);
        ((TextField) ventana.lookup("#campoHora")).setText(hora);
        ((TextField) ventana.lookup("#campoMotivo")).setText(motivo);
    }

    @SuppressWarnings("unchecked")
    private TableView<CitaPaciente> tabla() {
        return (TableView<CitaPaciente>) ventana.lookup("#tablaCitas");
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
