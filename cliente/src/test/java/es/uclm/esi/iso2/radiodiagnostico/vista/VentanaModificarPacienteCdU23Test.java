package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.paciente.DatosModificacionPaciente;
import es.uclm.esi.iso2.radiodiagnostico.paciente.DatosPaciente;
import java.time.LocalDate;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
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
 * CdU23, unidades VM ({@code obtenerDatos}), VD ({@code obtenerDni}), VP ({@code mostrarPaciente}),
 * VL ({@code limpiar}) y VB (botones). Diseño: docs/testing/CdU23-diseno-pruebas.md (4.7, 7.3 y 9).
 * {@code mostrarExito} y {@code mostrarError} abren un diálogo que bloquea y no se prueban aquí.
 */
@DisplayName("CdU23 · VentanaModificarPaciente")
class VentanaModificarPacienteCdU23Test {

    private VentanaModificarPaciente ventana;

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @BeforeEach
    void crearVentana() throws Exception {
        ventana = enHiloFx(VentanaModificarPaciente::new);
    }

    @Nested
    @DisplayName("VM, VD, VP, VL y VB · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VM: cada valor al menos una vez")
        @CsvSource(delimiter = '|', value = {
                "VM-EU-01 = VM-MC-04 | X1 X1 Z1 X1 | DATOS",
                "VM-EU-02 | X2 X2 Z2 X2 | NULO",
                "VM-EU-03 | X3 X3 Z5 X3 | DATOS",
                "VM-EU-04 | X4 X4 Z3 X4 | NULO",
                "VM-EU-05 | X1 X1 Z4 X1 | NULO",
                "VM-EU-06 | X1 X1 Z1 X2 | DATOS",
                "VM-EU-07 | X1 X1 Z1 X4 | DATOS"})
        void obtenerDatosEachUse(String id, String entradas, String esperado) throws Exception {
            comprobar(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("VD: DNI escrito")
        @CsvSource(delimiter = '|', value = {"VD-EU-01 | 12345678Z | 12345678Z", "VD-EU-02 | ' 12345678Z ' | 12345678Z",
                "VD-EU-03 | '' | ", "VD-EU-04 | '   ' | "})
        void obtenerDniEachUse(String id, String texto, String esperado) throws Exception {
            String dni = enHiloFx(() -> {
                ((TextField) ventana.lookup("#campoDniModificar")).setText(texto);
                return ventana.obtenerDni();
            });

            assertEquals(esperado, dni, id);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("VP: mostrarPaciente rellena el formulario y obtenerDatos lo devuelve igual")
        @CsvSource(delimiter = '|', value = {"VP-EU-01 | 600000000 | 600000000", "VP-EU-02 | | ''"})
        void mostrarPacienteEachUse(String id, String telefono, String telefonoEsperado) throws Exception {
            DatosPaciente paciente = new DatosPaciente("12345678Z", "Ana", "Pérez Ruiz",
                    LocalDate.of(1985, 3, 2), telefono);

            enHiloFx(() -> {
                ventana.mostrarPaciente(paciente);
                return null;
            });

            enHiloFx(() -> {
                assertEquals("12345678Z", ventana.obtenerDni(), id);
                assertEquals("02/03/1985", ((DatePicker) ventana.lookup("#campoFechaModificar")).getEditor().getText(), id);
                assertEquals(new DatosModificacionPaciente("Ana", "Pérez Ruiz", LocalDate.of(1985, 3, 2),
                        telefonoEsperado), ventana.obtenerDatos(), id);
                return null;
            });
        }

        @Test
        @DisplayName("VL-EU-01: limpiar vacía el formulario")
        void limpiarVaciaElFormulario() throws Exception {
            enHiloFx(() -> {
                ventana.mostrarPaciente(new DatosPaciente("12345678Z", "Ana", "Pérez Ruiz",
                        LocalDate.of(1985, 3, 2), "600000000"));
                ventana.limpiar();
                return null;
            });

            enHiloFx(() -> {
                assertNull(ventana.obtenerDni());
                assertNull(ventana.obtenerDatos());
                assertEquals("", ((TextField) ventana.lookup("#campoTelefonoModificar")).getText());
                return null;
            });
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("VB: cada botón ejecuta su acción")
        @CsvSource({"VB-EU-01, #botonBuscarPaciente", "VB-EU-02, #botonGuardarPaciente"})
        void botonesEachUse(String id, String boton) throws Exception {
            AtomicBoolean buscar = new AtomicBoolean(false);
            AtomicBoolean guardar = new AtomicBoolean(false);

            enHiloFx(() -> {
                ventana.alPulsarBuscar(() -> buscar.set(true));
                ventana.alPulsarGuardar(() -> guardar.set(true));
                ((Button) ventana.lookup(boton)).fire();
                return null;
            });

            assertTrue(boton.contains("Buscar") ? buscar.get() && !guardar.get() : guardar.get() && !buscar.get(), id);
        }
    }

    @Nested
    @DisplayName("VM · Pairwise y MC/DC")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VM-PW-01 a VM-PW-20")
        @CsvFileSource(resources = "/cdu23/vm-pairwise.csv", delimiter = '|')
        void obtenerDatosPairwise(String id, String entradas, String esperado) throws Exception {
            comprobar(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("MC/DC de «nombre vacío O apellidos vacíos O fecha vacía»")
        @CsvSource(delimiter = '|', value = {
                "VM-MC-01 | X2 X1 Z1 X1 | NULO", "VM-MC-02 | X1 X2 Z1 X1 | NULO", "VM-MC-03 | X1 X1 Z2 X1 | NULO"})
        void mcdcPairwise(String id, String entradas, String esperado) throws Exception {
            comprobar(id, entradas, esperado);
        }
    }

    /** Rellena nombre, apellidos, fecha y teléfono según los códigos y comprueba obtenerDatos. */
    private void comprobar(String id, String entradas, String esperado) throws Exception {
        String[] c = entradas.trim().split("\\s+");

        DatosModificacionPaciente datos = enHiloFx(() -> {
            ((TextField) ventana.lookup("#campoNombreModificar")).setText(texto(c[0], "Lucía"));
            ((TextField) ventana.lookup("#campoApellidosModificar")).setText(texto(c[1], "García López"));
            ((DatePicker) ventana.lookup("#campoFechaModificar")).getEditor().setText(fecha(c[2]));
            ((TextField) ventana.lookup("#campoTelefonoModificar")).setText(texto(c[3], "600111222"));
            return ventana.obtenerDatos();
        });

        if (esperado.equals("NULO")) {
            assertNull(datos, id);
        } else {
            String telefono = c[3].equals("X1") || c[3].equals("X3") ? "600111222" : "";
            assertEquals(new DatosModificacionPaciente("Lucía", "García López", LocalDate.of(1990, 5, 10), telefono),
                    datos, id);
        }
    }

    private static String texto(String codigo, String textoX1) {
        return switch (codigo) {
            case "X1" -> textoX1;
            case "X2" -> "";
            case "X3" -> " " + textoX1 + " ";
            case "X4" -> "   ";
            default -> throw new IllegalArgumentException(codigo);
        };
    }

    private static String fecha(String codigo) {
        return switch (codigo) {
            case "Z1" -> "10/05/1990";
            case "Z2" -> "";
            case "Z3" -> "1990-05-10";
            case "Z4" -> "31/02/1990";
            case "Z5" -> " 10/05/1990 ";
            default -> throw new IllegalArgumentException(codigo);
        };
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
