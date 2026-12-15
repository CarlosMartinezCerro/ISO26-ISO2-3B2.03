package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import es.uclm.esi.iso2.radiodiagnostico.informe.DatosCreacionInforme;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextInputControl;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU39, unidades VD, VT, VS, VR y VB. Diseño: docs/testing/CdU39-diseno-pruebas.md (apartados 4.3,
 * 4.4, 6.3 y 7.4). Si no hay pantalla, los tests se omiten. Datos ficticios (RGPD).
 */
@DisplayName("CdU39 · VentanaGuardarInformeLocal")
class VentanaGuardarInformeLocalCdU39Test {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    /** T1 a T18 del apartado 4.3. */
    private static final String[] TEXTO = {"10/12/2026", "", " 10/12/2026 ", "10-12-2026", "1/12/2026",
        "28/02/2026", "29/02/2026", "29/02/2028", "30/02/2028", "30/04/2026", "31/04/2026", "30/12/2026",
        "31/12/2026", "32/12/2026", "01/12/2026", "00/12/2026", "10/13/2026", "01/01/2027"};
    private static final String[] CAMPOS = {"#campoDniMedico", "#campoDniPaciente", "#campoEspecialidad",
        "#campoMotivoConsulta", "#campoAntecedentes", "#campoHistorialEspecialidad", "#campoConsultaActual",
        "#campoDiagnostico", "#campoPruebas", "#campoTratamiento", "#campoAnamnesis"};

    private VentanaGuardarInformeLocal ventana;
    private Stage escenario;

    @TempDir
    Path carpeta;

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @BeforeEach
    void prepararVentana() throws Exception {
        enHiloFx(() -> {
            ventana = new VentanaGuardarInformeLocal();
            escenario = new Stage();
            escenario.setScene(new Scene(ventana, 800, 600));
            escenario.show();
            return null;
        });
    }

    @AfterEach
    void cerrarVentana() throws Exception {
        if (escenario != null) {
            enHiloFx(() -> {
                escenario.close();
                return null;
            });
        }
    }

    @Nested
    @DisplayName("VD, VT, VS, VR y VB · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VD-EU · cada T con C1, y C2 con T1")
        @CsvSource(delimiter = '|', value = {
                "VD-PW-01 = VD-EU (T1) = VD-DC-01/02 (false) | T1 C1 | F(2026-12-10)",
                "VD-PW-02 = VD-EU (C2) = VD-DC-03/04 = VD-MC-03 | T1 C2 | F(2026-12-10)",
                "VD-PW-03 = VD-DC-01 (true) | T2 C1 | NULO",
                "VD-PW-05 | T3 C1 | F(2026-12-10)",
                "VD-PW-07 = VD-DC-02 (true) | T4 C1 | NULO+TEXTO",
                "VD-PW-09 | T5 C1 | NULO+TEXTO",
                "VD-PW-11 | T6 C1 | F(2026-02-28)",
                "VD-PW-15 | T8 C1 | F(2028-02-29)",
                "VD-PW-19 | T10 C1 | F(2026-04-30)",
                "VD-PW-23 | T12 C1 | F(2026-12-30)",
                "VD-PW-25 | T13 C1 | F(2026-12-31)",
                "VD-PW-27 | T14 C1 | NULO+TEXTO",
                "VD-PW-29 | T15 C1 | F(2026-12-01)",
                "VD-PW-31 | T16 C1 | NULO+TEXTO",
                "VD-PW-33 | T17 C1 | NULO+TEXTO",
                "VD-PW-35 | T18 C1 | F(2027-01-01)"})
        void fechaEachUse(String id, String entradas, String esperado) throws Exception {
            comprobarFecha(id, entradas, esperado);
        }

        @Test
        @DisplayName("VT-EU-01 · los textos se devuelven tal cual")
        void textosTalCual() throws Exception {
            DatosCreacionInforme datos = enHiloFx(() -> {
                texto("#campoDniMedico").setText(" 00000000T ");
                texto("#campoEspecialidad").setText("");
                texto("#campoDiagnostico").setText("Esguince leve");
                return ventana.obtenerDatos();
            });
            assertEquals(" 00000000T ", datos.dniMedico(), "VT-EU-01");
            assertEquals("", datos.especialidad(), "VT-EU-01");
            assertEquals("Esguince leve", datos.diagnostico(), "VT-EU-01");
            assertEquals("", datos.dniPaciente(), "VT-EU-01");
            assertEquals("", datos.historialEspecialidad(), "VT-EU-01");
            assertEquals(Boolean.FALSE, datos.alta(), "VT-EU-01");
        }

        @Test
        @DisplayName("VS-EU-01 = VS-DC-01 (false) = VS-DC-02 (false) · ruta elegida")
        void rutaElegida() throws Exception {
            File fichero = carpeta.resolve("informe.json").toFile();
            Path ruta = enHiloFx(() -> {
                ventana.usarSelectorDestino(nombre -> fichero);
                return ventana.elegirDestino("informe-local-2026-12-10.json");
            });
            assertEquals(fichero.toPath(), ruta, "VS-EU-01");
        }

        @Test
        @DisplayName("VS-EU-02 = VS-DC-01 (true) · diálogo cancelado")
        void cancelado() throws Exception {
            Path ruta = enHiloFx(() -> {
                ventana.usarSelectorDestino(nombre -> null);
                return ventana.elegirDestino("informe-local-2026-12-10.json");
            });
            assertNull(ruta, "VS-EU-02");
        }

        @Test
        @DisplayName("VS-EU-03 · el selector recibe el nombre sugerido")
        void nombreSugerido() throws Exception {
            List<String> recibidos = new ArrayList<>();
            enHiloFx(() -> {
                ventana.usarSelectorDestino(nombre -> {
                    recibidos.add(nombre);
                    return null;
                });
                return ventana.elegirDestino("informe-local-2026-12-10.json");
            });
            assertEquals(List.of("informe-local-2026-12-10.json"), recibidos, "VS-EU-03");
        }

        @Test
        @DisplayName("VS-EU-04 = VS-DC-02 (true) · selector obligatorio")
        void selectorObligatorio() {
            assertThrows(NullPointerException.class, () -> ventana.usarSelectorDestino(null), "VS-EU-04");
        }

        @Test
        @DisplayName("VR-EU-01 · estado inicial")
        void estadoInicial() throws Exception {
            String hoy = FORMATO.format(LocalDate.now());
            enHiloFx(() -> {
                for (String campo : CAMPOS) {
                    assertEquals("", texto(campo).getText(), "VR-EU-01: " + campo);
                }
                assertEquals(hoy, fecha().getEditor().getText(), "VR-EU-01: fecha de hoy");
                Button boton = (Button) ventana.lookup("#botonGuardarInformeLocal");
                assertEquals("Guardar en fichero…", boton.getText(), "VR-EU-01");
                assertTrue(boton.isDefaultButton(), "VR-EU-01: botón por defecto");
                return null;
            });
            assertEquals("Radiodiagnóstico - CdU39: Guardar informe local", VentanaGuardarInformeLocal.TITULO, "VR-EU-01");
        }

        @Test
        @DisplayName("VR-EU-02 · limpiar tras rellenar")
        void limpiarTrasRellenar() throws Exception {
            LocalDate hoy = LocalDate.now();
            DatosCreacionInforme datos = enHiloFx(() -> {
                for (String campo : CAMPOS) {
                    texto(campo).setText("Texto ficticio");
                }
                fecha().getEditor().setText("29/02/2028");
                fecha().commitValue();
                ventana.limpiar();
                for (String campo : CAMPOS) {
                    assertEquals("", texto(campo).getText(), "VR-EU-02: " + campo);
                }
                assertEquals(FORMATO.format(hoy), fecha().getEditor().getText(), "VR-EU-02: fecha de hoy");
                return ventana.obtenerDatos();
            });
            assertEquals(hoy, datos.fecha(), "VR-EU-02");
        }

        @Test
        @DisplayName("VB-EU-01 · el botón ejecuta la acción una vez")
        void botonEjecuta() throws Exception {
            AtomicInteger veces = new AtomicInteger();
            enHiloFx(() -> {
                ventana.alPulsarGuardar(veces::incrementAndGet);
                ((Button) ventana.lookup("#botonGuardarInformeLocal")).fire();
                return null;
            });
            assertEquals(1, veces.get(), "VB-EU-01");
        }

        @Test
        @DisplayName("VB-EU-02 · botón sin acción")
        void botonSinAccion() throws Exception {
            boolean pulsado = enHiloFx(() -> {
                ((Button) ventana.lookup("#botonGuardarInformeLocal")).fire();
                return true;
            });
            assertTrue(pulsado, "VB-EU-02: sin excepción");
        }
    }

    @Nested
    @DisplayName("VD · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VD-PW (los que no son each use ni ⚠)")
        @CsvSource(delimiter = '|', value = {
                "VD-PW-04 = VD-DC-03 (en blanco) = VD-DC-04 (true) = VD-MC-02 | T2 C2 | NULO",
                "VD-PW-06 | T3 C2 | F(2026-12-10)",
                "VD-PW-12 | T6 C2 | F(2026-02-28)",
                "VD-PW-16 | T8 C2 | F(2028-02-29)",
                "VD-PW-20 | T10 C2 | F(2026-04-30)",
                "VD-PW-24 | T12 C2 | F(2026-12-30)",
                "VD-PW-26 | T13 C2 | F(2026-12-31)",
                "VD-PW-30 | T15 C2 | F(2026-12-01)",
                "VD-PW-36 | T18 C2 | F(2027-01-01)"})
        void fechaPairwise(String id, String entradas, String esperado) throws Exception {
            comprobarFecha(id, entradas, esperado);
        }
    }

    // ---------------------------------------------------------------- posibles fallos (anexo A)

    @ParameterizedTest(name = "{0}")
    @DisplayName("⚠ PX-8 · un día que no existe no se corrige")
    @CsvSource(delimiter = '|', value = {
            "VD-PW-13 = VD-EU (T7) | T7 C1 | NULO+TEXTO",
            "VD-PW-14 (también PX-10) | T7 C2 | NULO+TEXTO",
            "VD-PW-17 = VD-EU (T9) | T9 C1 | NULO+TEXTO",
            "VD-PW-18 (también PX-10) | T9 C2 | NULO+TEXTO",
            "VD-PW-21 = VD-EU (T11) | T11 C1 | NULO+TEXTO",
            "VD-PW-22 (también PX-10) | T11 C2 | NULO+TEXTO"})
    void posibleFalloPx8DiaQueNoExiste(String id, String entradas, String esperado) throws Exception {
        comprobarFecha(id, entradas, esperado);
    }

    @Test
    @DisplayName("⚠ PX-9 · VR-EU-03 · limpiar con la fecha sin confirmar")
    void posibleFalloPx9LimpiarFechaSinConfirmar() throws Exception {
        String hoy = FORMATO.format(LocalDate.now());
        String mostrado = enHiloFx(() -> {
            fecha().getEditor().setText("29/02/2028");
            ventana.limpiar();
            return fecha().getEditor().getText();
        });
        assertEquals(hoy, mostrado, "VR-EU-03");
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("⚠ PX-10 · al confirmar una fecha mal escrita se conserva el texto")
    @CsvSource(delimiter = '|', value = {
            "VD-PW-08 = VD-DC-03 (no se lee) | T4 C2 | NULO+TEXTO",
            "VD-PW-10 | T5 C2 | NULO+TEXTO",
            "VD-PW-28 | T14 C2 | NULO+TEXTO",
            "VD-PW-32 | T16 C2 | NULO+TEXTO",
            "VD-PW-34 | T17 C2 | NULO+TEXTO"})
    void posibleFalloPx10FechaMalEscritaConfirmada(String id, String entradas, String esperado) throws Exception {
        comprobarFecha(id, entradas, esperado);
    }

    // ---------------------------------------------------------------- oráculo de VD

    private void comprobarFecha(String id, String entradas, String esperado) throws Exception {
        String[] c = entradas.trim().split("\\s+");
        String escrito = TEXTO[Integer.parseInt(c[0].substring(1)) - 1];
        boolean confirmar = "C2".equals(c[1]);
        Object[] leido = enHiloFx(() -> {
            // Corrección del oráculo (anexo C): se parte de otra fecha para que, al confirmar, JavaFX
            // reescriba siempre el campo aunque la fecha escrita sea la de hoy (VD-PW-06).
            fecha().setValue(LocalDate.of(2020, 1, 1));
            fecha().getEditor().setText(escrito);
            if (confirmar) {
                fecha().commitValue();
            }
            return new Object[] {ventana.obtenerDatos().fecha(), ventana.obtenerTextoFecha()};
        });
        LocalDate fechaLeida = (LocalDate) leido[0];
        String textoLeido = (String) leido[1];
        if (esperado.startsWith("F(")) {
            LocalDate esperada = LocalDate.parse(esperado.substring(2, esperado.length() - 1));
            assertEquals(esperada, fechaLeida, id);
            assertEquals(confirmar ? FORMATO.format(esperada) : escrito, textoLeido, id + ": texto del campo");
        } else {
            assertNull(fechaLeida, id + ": la fecha es null; el campo muestra «" + textoLeido + "»");
            assertEquals(escrito, textoLeido, id + ": se conserva lo escrito");
            assertFalse("NULO".equals(esperado) && !escrito.isEmpty(), id + ": NULO solo con el campo vacío");
        }
    }

    private TextInputControl texto(String id) {
        return (TextInputControl) ventana.lookup(id);
    }

    private DatePicker fecha() {
        return (DatePicker) ventana.lookup("#campoFecha");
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
        try {
            return resultado.get(10, TimeUnit.SECONDS);
        } catch (java.util.concurrent.ExecutionException e) {
            if (e.getCause() instanceof AssertionError fallo) {
                throw fallo;
            }
            throw e;
        }
    }
}
