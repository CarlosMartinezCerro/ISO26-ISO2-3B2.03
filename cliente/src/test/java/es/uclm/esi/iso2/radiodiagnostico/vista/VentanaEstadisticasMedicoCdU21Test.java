package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.estadisticas.EstadisticasSolicitudesMedico;
import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU21, unidades VT (lectura y resultado) y VF (formato de los textos) de {@link VentanaEstadisticasMedico}.
 * Diseño: docs/testing/CdU21-diseno-pruebas.md.
 */
@DisplayName("CdU21 · VentanaEstadisticasMedico")
class VentanaEstadisticasMedicoCdU21Test {

    static final EstadisticasSolicitudesMedico COMPLETAS = new EstadisticasSolicitudesMedico("00000001R", "2026-11-08",
            "2026-12-08", 5, 1, 3, 1, 3, 8.7, 1, 15, Map.of("TAC", 2, "Resonancia", 1),
            Map.of("Sala 2", 2, "Sala 1", 1), 1, 3, 2, 66.7);
    static final EstadisticasSolicitudesMedico VACIAS = new EstadisticasSolicitudesMedico("00000001R", null,
            "2026-12-08", 0, 0, 0, 0, 0, null, null, null, Map.of(), Map.of(), 0, 0, 0, null);

    private VentanaEstadisticasMedico ventana;

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @BeforeEach
    void crearVentana() throws Exception {
        ventana = enHiloFx(VentanaEstadisticasMedico::new);
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("VT-EU-01 a VT-EU-04: DNI escrito")
    @CsvSource(delimiter = '|', nullValues = "NULL", value = {
            "VT-EU-01 | 00000001R | 00000001R", "VT-EU-02 | '  00000001R ' | 00000001R",
            "VT-EU-03 | '   ' | ''", "VT-EU-04 | NULL | ''"})
    void dni(String id, String escrito, String leido) throws Exception {
        assertEquals(leido, enHiloFx(() -> {
            ((TextField) ventana.lookup("#campoDni")).setText(escrito);
            return ventana.obtenerDniMedico();
        }), id);
    }

    @Test
    @DisplayName("VT-EU-05 y VT-EU-06: fechas elegidas y sin elegir")
    void fechas() throws Exception {
        LocalDate[] r = enHiloFx(() -> new LocalDate[] {ventana.obtenerDesde(), ventana.obtenerHasta()});
        assertNull(r[0]);
        assertNull(r[1]);
        r = enHiloFx(() -> {
            ((DatePicker) ventana.lookup("#selectorDesde")).setValue(LocalDate.of(2026, 11, 8));
            ((DatePicker) ventana.lookup("#selectorHasta")).setValue(LocalDate.of(2026, 11, 28));
            return new LocalDate[] {ventana.obtenerDesde(), ventana.obtenerHasta()};
        });
        assertEquals(LocalDate.of(2026, 11, 8), r[0]);
        assertEquals(LocalDate.of(2026, 11, 28), r[1]);
    }

    @Test
    @DisplayName("VT-EU-07: estadísticas completas en verde")
    void completas() throws Exception {
        String[] t = enHiloFx(() -> {
            ventana.mostrarEstadisticas("Estadísticas de sus solicitudes.", COMPLETAS);
            return textos();
        });
        assertEquals("Estadísticas de sus solicitudes.", t[0]);
        assertEquals(VentanaEstadisticasMedico.ESTILO_EXITO, t[5]);
        assertEquals("5 (pendientes 1, citadas 3, canceladas 1)", t[1]);
        assertEquals("media 8,7 días (mínimo 1, máximo 15) en 3 citas", t[2]);
        assertEquals("por prueba: Resonancia 1, TAC 2; por sala: Sala 1 1, Sala 2 2; realizadas: 1", t[3]);
        assertEquals("66,7 % (2 de 3 repeticiones citadas)", t[4]);
    }

    @Test
    @DisplayName("VT-EU-08: sin datos se muestra «—»")
    void vacias() throws Exception {
        String[] t = enHiloFx(() -> {
            ventana.mostrarEstadisticas("No tiene solicitudes en el periodo elegido.", VACIAS);
            return textos();
        });
        assertEquals("0 (pendientes 0, citadas 0, canceladas 0)", t[1]);
        assertEquals(VentanaEstadisticasMedico.SIN_DATO, t[2]);
        assertEquals(VentanaEstadisticasMedico.SIN_DATO, t[3]);
        assertEquals(VentanaEstadisticasMedico.SIN_DATO, t[4]);
    }

    @Test
    @DisplayName("VT-EU-09: un error en rojo vacía las estadísticas anteriores")
    void error() throws Exception {
        String[] t = enHiloFx(() -> {
            ventana.mostrarEstadisticas("ok", COMPLETAS);
            ventana.mostrarError("Fallo");
            return textos();
        });
        assertEquals("Fallo", t[0]);
        assertEquals(VentanaEstadisticasMedico.ESTILO_ERROR, t[5]);
        assertEquals("", t[1] + t[2] + t[3] + t[4]);
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("VF-VL-01 a VF-VL-04: formato de la espera y la adherencia")
    @CsvSource(delimiter = '|', nullValues = "NULL", value = {
            "VF-VL-01 | 0 | NULL | 0 | NULL | — | —",
            "VF-VL-02 | 1 | 0.0 | 1 | 0.0 | media 0,0 días (mínimo 0, máximo 0) en 1 citas | 0,0 % (0 de 1 repeticiones citadas)",
            "VF-VL-03 | 2 | 12.5 | 4 | 100.0 | media 12,5 días (mínimo 0, máximo 0) en 2 citas | 100,0 % (4 de 4 repeticiones citadas)",
            "VF-CJ-01 | 3 | NULL | 2 | NULL | — | —"})
    void formato(String id, int citas, Double media, int vencidas, Double adherencia, String espera, String adh) {
        EstadisticasSolicitudesMedico e = new EstadisticasSolicitudesMedico("00000001R", null, "2026-12-08", 1, 0, 1, 0,
                citas, media, 0, 0, Map.of(), Map.of(), 0, vencidas, adherencia == null ? 0 : (int) (vencidas
                * adherencia / 100), adherencia);
        assertEquals(espera, VentanaEstadisticasMedico.textoEspera(e), id);
        assertEquals(adh, VentanaEstadisticasMedico.textoAdherencia(e), id);
    }

    @Test
    @DisplayName("VT-EU-10: el botón ejecuta la acción del controlador una vez")
    void boton() throws Exception {
        AtomicInteger pulsaciones = new AtomicInteger();
        enHiloFx(() -> {
            ventana.alPulsarConsultar(pulsaciones::incrementAndGet);
            ((Button) ventana.lookup("#botonConsultar")).fire();
            return null;
        });
        assertEquals(1, pulsaciones.get());
    }

    @Test
    @DisplayName("VT-EU-11: título del CdU21")
    void titulo() {
        assertTrue(VentanaEstadisticasMedico.TITULO.contains("CdU21"));
    }

    private String[] textos() {
        Label estado = (Label) ventana.lookup("#etiquetaEstado");
        return new String[] {estado.getText(), ((Label) ventana.lookup("#etiquetaSolicitudes")).getText(),
            ((Label) ventana.lookup("#etiquetaEspera")).getText(), ((Label) ventana.lookup("#etiquetaRecursos")).getText(),
            ((Label) ventana.lookup("#etiquetaAdherencia")).getText(), estado.getStyle()};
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
