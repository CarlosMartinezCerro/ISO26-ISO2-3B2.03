package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import es.uclm.esi.iso2.radiodiagnostico.cita.DatosConfirmacionCita;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU2, unidad VA ({@code obtenerDatos}). Diseño: docs/testing/CdU2-diseno-pruebas.md (4.4, 7.2 y 9).
 * Con dos variables, pairwise coincide con el producto cartesiano (16 casos) y contiene a each use.
 * Solo están los casos que no cubre {@link VentanaConfirmarCitaTest} (VA-PW-02 y VA-PW-11).
 */
@DisplayName("CdU2 · VentanaConfirmarCita")
class VentanaConfirmarCitaCdU2Test {

    private VentanaConfirmarCita ventana;

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @BeforeEach
    void crearVentana() throws Exception {
        ventana = enHiloFx(VentanaConfirmarCita::new);
    }

    @Nested
    @DisplayName("VA · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VA-PW-01, 06 y 16")
        @CsvSource({"VA-PW-01 = VA-MC-03, X1, X1, DATOS", "VA-PW-06, X2, X2, NULO",
                "VA-PW-16, X4, X4, NULO"})
        void obtenerDatosEachUse(String id, String codigo, String dni, String esperado) throws Exception {
            comprobar(id, codigo, dni, esperado);
        }
    }

    @Nested
    @DisplayName("VA · Pairwise y MC/DC")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("Resto del producto cartesiano")
        @CsvSource({
                "VA-PW-03, X1, X3, DATOS", "VA-PW-04, X1, X4, NULO",
                "VA-PW-05 = VA-MC-01, X2, X1, NULO", "VA-PW-07, X2, X3, NULO", "VA-PW-08, X2, X4, NULO",
                "VA-PW-09, X3, X1, DATOS", "VA-PW-10, X3, X2, NULO", "VA-PW-12, X3, X4, NULO",
                "VA-PW-13, X4, X1, NULO", "VA-PW-14, X4, X2, NULO", "VA-PW-15, X4, X3, NULO"})
        void obtenerDatosPairwise(String id, String codigo, String dni, String esperado) throws Exception {
            comprobar(id, codigo, dni, esperado);
        }
    }

    private void comprobar(String id, String codigo, String dni, String esperado) throws Exception {
        DatosConfirmacionCita datos = enHiloFx(() -> {
            ((TextField) ventana.lookup("#campoCita")).setText(texto(codigo, "CITA-SOL-001"));
            ((TextField) ventana.lookup("#campoDni")).setText(texto(dni, "12345678Z"));
            return ventana.obtenerDatos();
        });

        if (esperado.equals("NULO")) {
            assertNull(datos, id);
        } else {
            assertEquals(new DatosConfirmacionCita("CITA-SOL-001", "12345678Z"), datos, id);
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
