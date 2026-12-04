package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;

import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaMedico;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosAgendaMedico;
import java.time.LocalDate;
import java.time.LocalDateTime;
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
 * Pruebas de la ventana del CdU28 diseñadas en {@code docs/testing/CdU28-diseno-pruebas.md}
 * (unidades VF, VD, VM y VB). Los diálogos no se prueban porque bloquean hasta que alguien los cierra.
 * Si no hay pantalla (por ejemplo en el CI) los tests se omiten.
 */
@DisplayName("CdU28 · Ventana de gestionar agenda")
class VentanaGestionarAgendaCdU28Test {

    private static final LocalDate DIA = LocalDate.of(2027, 3, 16);

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @Nested
    @DisplayName("VF · obtenerFecha: valores límite")
    class Fecha {

        @ParameterizedTest(name = "{0} · «{1}» → {2}")
        @CsvSource({
                "VF-VL-01, 16/03/2027, 2027-03-16",
                "VF-VL-02, ' 16/03/2027 ', 2027-03-16",
                "VF-VL-03, 28/02/2027, 2027-02-28",
                "VF-VL-04, 29/02/2027, null",        // 2027 no es bisiesto
                "VF-VL-05, 29/02/2028, 2028-02-29",
                "VF-VL-06, 31/04/2027, null",
                "VF-VL-07, 2027-03-16, null",        // formato de la API, no del usuario
                "VF-VL-08, 1/3/2027, null",
                "VF-VL-09, '', null",
        })
        @DisplayName("VF · fecha dd/mm/aaaa estricta (apartado 4.7)")
        void fecha(String id, String texto, String esperado) throws Exception {
            VentanaGestionarAgenda ventana = enHiloFx(VentanaGestionarAgenda::new);
            LocalDate fecha = enHiloFx(() -> {
                escribir(ventana, "#campoFechaAgenda", texto);
                return ventana.obtenerFecha();
            });
            assertEquals(esperado.equals("null") ? null : LocalDate.parse(esperado), fecha, id);
        }
    }

    @Nested
    @DisplayName("VD · obtenerDatosAgenda: each use y MC/DC")
    class Datos {

        @ParameterizedTest(name = "{0} · vacío: {1} → {2}")
        @CsvSource({
                "VD-EU-01, ninguno, datos",
                "VD-MC-01, medico, null",
                "VD-MC-02, fecha, null",
                "VD-MC-03, inicio, null",
                "VD-MC-04, fin, null",
                "VD-MC-05, sala, null",
        })
        @DisplayName("VD · cada campo vacío hace que no haya datos (apartado 9)")
        void datos(String id, String vacio, String esperado) throws Exception {
            VentanaGestionarAgenda ventana = enHiloFx(VentanaGestionarAgenda::new);
            DatosAgendaMedico datos = enHiloFx(() -> {
                escribir(ventana, "#campoMedicoAgenda", vacio.equals("medico") ? " " : " 00000001R ");
                escribir(ventana, "#campoFechaAgenda", vacio.equals("fecha") ? "" : "16/03/2027");
                escribir(ventana, "#campoHoraInicio", vacio.equals("inicio") ? "" : "09:00");
                escribir(ventana, "#campoHoraFin", vacio.equals("fin") ? "" : " 14:00");
                escribir(ventana, "#campoSalaAgenda", vacio.equals("sala") ? "\t" : "SALA-1");
                return ventana.obtenerDatosAgenda();
            });
            assertEquals(esperado.equals("null") ? null
                    : new DatosAgendaMedico("00000001R", DIA, "09:00", "14:00", "SALA-1"), datos, id);
        }
    }

    @Nested
    @DisplayName("VM y VB · mostrar, limpiar y botones")
    class MostrarYBotones {

        @Test
        @DisplayName("VM-EU-01 · mostrarAgenda rellena la etiqueta, los campos y la tabla; limpiarAgenda las vacía")
        void mostrarYLimpiar() throws Exception {
            VentanaGestionarAgenda ventana = enHiloFx(VentanaGestionarAgenda::new);
            AgendaMedico agenda = new AgendaMedico("00000001R", DIA, LocalTime.of(9, 0), LocalTime.of(14, 0), "SALA-1");
            CitaPaciente cita = new CitaPaciente("CITA-1", "SOL-1", "FICTICIO-001", "Radiografía",
                    LocalDateTime.of(2027, 3, 16, 10, 0), "SALA-1", "ASIGNADA");

            Object[] mostrado = enHiloFx(() -> {
                ventana.mostrarAgenda(agenda, List.of(cita));
                return new Object[] {((Label) ventana.lookup("#etiquetaAgenda")).getText(),
                    ((TextInputControl) ventana.lookup("#campoHoraInicio")).getText(),
                    ((TextInputControl) ventana.lookup("#campoSalaAgenda")).getText(),
                    ((TableView<?>) ventana.lookup("#tablaCitasAgenda")).getItems().size()};
            });
            assertEquals("Agenda de 00000001R el 16/03/2027: 09:00-14:00 en SALA-1 (1 cita(s)).", mostrado[0]);
            assertEquals("09:00", mostrado[1]);
            assertEquals("SALA-1", mostrado[2]);
            assertEquals(1, mostrado[3]);

            Object[] limpio = enHiloFx(() -> {
                ventana.limpiarAgenda();
                return new Object[] {((Label) ventana.lookup("#etiquetaAgenda")).getText(),
                    ((TableView<?>) ventana.lookup("#tablaCitasAgenda")).getItems().size()};
            });
            assertEquals(VentanaGestionarAgenda.SIN_AGENDA, limpio[0]);
            assertEquals(0, limpio[1]);
        }

        @Test
        @DisplayName("VB-EU-01 · cada botón ejecuta su acción")
        void botones() throws Exception {
            VentanaGestionarAgenda ventana = enHiloFx(VentanaGestionarAgenda::new);
            AtomicInteger consultar = new AtomicInteger();
            AtomicInteger guardar = new AtomicInteger();
            AtomicInteger cerrar = new AtomicInteger();

            enHiloFx(() -> {
                ventana.alPulsarConsultar(consultar::incrementAndGet);
                ventana.alPulsarGuardar(guardar::incrementAndGet);
                ventana.alPulsarCerrar(cerrar::incrementAndGet);
                ((Button) ventana.lookup("#botonConsultarAgenda")).fire();
                ((Button) ventana.lookup("#botonGuardarAgenda")).fire();
                ((Button) ventana.lookup("#botonGuardarAgenda")).fire();
                ((Button) ventana.lookup("#botonCerrarAgenda")).fire();
                return null;
            });

            assertEquals(1, consultar.get());
            assertEquals(2, guardar.get());
            assertEquals(1, cerrar.get());
        }
    }

    private static void escribir(VentanaGestionarAgenda ventana, String id, String texto) {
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
