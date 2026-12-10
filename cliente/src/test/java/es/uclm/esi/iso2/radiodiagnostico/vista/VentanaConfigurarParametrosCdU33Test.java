package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import es.uclm.esi.iso2.radiodiagnostico.configuracion.DatosHorario;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.DatosTipoPrueba;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.HorarioCitacion;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.TipoPrueba;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableView;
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
 * CdU33, unidades VH, VN, VC, VP y VB. Diseño: docs/testing/CdU33-diseno-pruebas.md (apartado 4.10).
 * Si no hay pantalla, los tests se omiten. Datos ficticios (RGPD).
 */
@DisplayName("CdU33 · VentanaConfigurarParametros")
class VentanaConfigurarParametrosCdU33Test {

    private static final String[] APERTURA = {"09:00", "9:00", "", "24:00", "9:60", "09:00:30", " 9:00 "};
    private static final String[] CIERRE = {"14:00", "", "14:5", "23:50"};
    private static final LocalTime[] CIERRE_LEIDO = {LocalTime.of(14, 0), null, null, LocalTime.of(23, 50)};
    private static final String[] NOMBRES = {"Densitometría", " Densitometría ", "", " "};
    private static final TipoPrueba TAC = new TipoPrueba("TAC", true, true);
    private static final TipoPrueba RADIOGRAFIA = new TipoPrueba("Radiografía", false, true);

    private VentanaConfigurarParametros ventana;

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @BeforeEach
    void crearVentana() throws Exception {
        ventana = enHiloFx(() -> {
            VentanaConfigurarParametros nueva = new VentanaConfigurarParametros();
            nueva.mostrarParametros(null, List.of(TAC, RADIOGRAFIA));
            return nueva;
        });
    }

    @Nested
    @DisplayName("VH, VC, VP y VB · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VH-EU-01 a VH-EU-10")
        @CsvSource(delimiter = '|', value = {
                "VH-EU-01 = VH-PW-01 = VH-DC-01 (false) = VH-MC-04 | A1 C1 D1 | DATOS",
                "VH-EU-02 | A2 C4 D1 | DATOS",
                "VH-EU-03 = VH-PW-25 | A7 C1 D1 | DATOS",
                "VH-EU-04 = VH-PW-09 = VH-DC-01 (true) = VH-MC-01 | A3 C1 D1 | NULO",
                "VH-EU-05 = VH-PW-13 | A4 C1 D1 | NULO",
                "VH-EU-06 = VH-PW-17 | A5 C1 D1 | NULO",
                "VH-EU-07 = VH-PW-21 | A6 C1 D1 | NULO",
                "VH-EU-08 = VH-MC-02 | A1 C2 D1 | NULO",
                "VH-EU-09 = VH-PW-03 | A1 C3 D1 | NULO",
                "VH-EU-10 = VH-MC-03 | A1 C1 D2 | NULO"})
        void horarioEachUse(String id, String entradas, String esperado) throws Exception {
            comprobarHorario(id, entradas, esperado);
        }

        @Test
        @DisplayName("VC-EU-01 = VC-DC-01 (true): sin tipo seleccionado")
        void sinSeleccion() throws Exception {
            assertNull(enHiloFx(ventana::obtenerCambioTipo));
        }

        @Test
        @DisplayName("VC-EU-02 = VC-DC-01 (false): tipo seleccionado y casillas cambiadas")
        void tipoSeleccionado() throws Exception {
            DatosTipoPrueba datos = enHiloFx(() -> {
                tabla().getSelectionModel().select(TAC);
                casilla("#campoDisponible").setSelected(false);
                casilla("#campoSeguimiento").setSelected(true);
                return ventana.obtenerCambioTipo();
            });

            assertEquals(new DatosTipoPrueba("TAC", true, false), datos);
        }

        @Test
        @DisplayName("VC-EU-03 = VC-DC-02 (true): al seleccionar una fila, las casillas toman sus valores")
        void seleccionarFila() throws Exception {
            List<Boolean> casillas = enHiloFx(() -> {
                casilla("#campoDisponible").setSelected(false);
                casilla("#campoSeguimiento").setSelected(true);
                tabla().getSelectionModel().select(RADIOGRAFIA);
                return List.of(casilla("#campoDisponible").isSelected(), casilla("#campoSeguimiento").isSelected());
            });

            assertEquals(List.of(true, false), casillas);
        }

        @Test
        @DisplayName("VC-EU-04 = VC-DC-02 (false): al quitar la selección, las casillas no cambian")
        void quitarSeleccion() throws Exception {
            List<Boolean> casillas = enHiloFx(() -> {
                tabla().getSelectionModel().select(RADIOGRAFIA);
                casilla("#campoDisponible").setSelected(false);
                casilla("#campoSeguimiento").setSelected(true);
                tabla().getSelectionModel().clearSelection();
                return List.of(casilla("#campoDisponible").isSelected(), casilla("#campoSeguimiento").isSelected());
            });

            assertEquals(List.of(false, true), casillas);
        }

        @Test
        @DisplayName("VP-EU-01 = VP-DC-01 (false): mostrar un horario y dos tipos")
        void mostrarHorario() throws Exception {
            List<Object> mostrado = enHiloFx(() -> {
                ventana.mostrarParametros(new HorarioCitacion(LocalTime.of(9, 0), LocalTime.of(14, 0), 60),
                        List.of(TAC, RADIOGRAFIA));
                TableView<TipoPrueba> tabla = tabla();
                return List.of(texto("#campoApertura"), texto("#campoCierre"), duracion().getValue(),
                        tabla.getItems(), tabla.getColumns().get(1).getCellData(0), tabla.getColumns().get(1).getCellData(1),
                        tabla.getColumns().get(2).getCellData(1));
            });

            assertEquals(List.of("9:00", "14:00", 60, List.of(TAC, RADIOGRAFIA), "Sí", "No", "Sí"), mostrado);
        }

        @Test
        @DisplayName("VP-EU-02 = VP-DC-01 (true): sin horario")
        void sinHorario() throws Exception {
            List<Object> mostrado = enHiloFx(() -> {
                ventana.mostrarParametros(new HorarioCitacion(LocalTime.of(9, 0), LocalTime.of(14, 0), 60), List.of());
                ventana.mostrarParametros(null, List.of(TAC));
                return java.util.Arrays.asList(texto("#campoApertura"), texto("#campoCierre"), duracion().getValue());
            });

            assertEquals(java.util.Arrays.asList("", "", null), mostrado);
        }

        @Test
        @DisplayName("VP-EU-03: sin tipos")
        void sinTipos() throws Exception {
            assertEquals(0, (int) enHiloFx(() -> {
                ventana.mostrarParametros(null, List.of());
                return tabla().getItems().size();
            }));
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("VB-EU-01 a VB-EU-04: cada botón ejecuta su acción una vez")
        @CsvSource(delimiter = '|', value = {
                "VB-EU-01 | botonGuardarHorario", "VB-EU-02 | botonRestablecer",
                "VB-EU-03 | botonGuardarTipo", "VB-EU-04 | botonAlta"})
        void botones(String id, String boton) throws Exception {
            AtomicInteger[] pulsaciones = {new AtomicInteger(), new AtomicInteger(), new AtomicInteger(),
                    new AtomicInteger()};
            enHiloFx(() -> {
                ventana.alPulsarGuardarHorario(pulsaciones[0]::incrementAndGet);
                ventana.alPulsarRestablecer(pulsaciones[1]::incrementAndGet);
                ventana.alPulsarGuardarTipo(pulsaciones[2]::incrementAndGet);
                ventana.alPulsarAlta(pulsaciones[3]::incrementAndGet);
                ((Button) ventana.lookup("#" + boton.trim())).fire();
                return null;
            });

            int pulsado = Integer.parseInt(id.trim().substring(id.trim().length() - 1)) - 1;
            for (int i = 0; i < pulsaciones.length; i++) {
                assertEquals(i == pulsado ? 1 : 0, pulsaciones[i].get(), id + ": acción " + (i + 1));
            }
        }
    }

    @Nested
    @DisplayName("VH y VN · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VH-PW-01 a VH-PW-28 (sin los que repiten each use)")
        @CsvFileSource(resources = "/cdu33/vh-pairwise.csv", delimiter = '|')
        void horarioPairwise(String id, String entradas, String esperado) throws Exception {
            comprobarHorario(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("VN-PW-01 a VN-PW-08 (each use: 01, 02, 03, 05 y 07)")
        @CsvSource(delimiter = '|', value = {
                "VN-PW-01 = VN-DC-01 (false) | N1 S1 | DATOS(true)", "VN-PW-02 | N1 S2 | DATOS(false)",
                "VN-PW-03 | N2 S1 | DATOS(true)", "VN-PW-04 | N2 S2 | DATOS(false)",
                "VN-PW-05 = VN-DC-01 (true) | N3 S1 | NULO", "VN-PW-06 | N3 S2 | NULO",
                "VN-PW-07 | N4 S1 | NULO", "VN-PW-08 | N4 S2 | NULO"})
        void nuevoTipoPairwise(String id, String entradas, String esperado) throws Exception {
            String[] codigos = entradas.trim().split(" ");
            boolean seguimiento = codigos[1].equals("S1");
            DatosTipoPrueba datos = enHiloFx(() -> {
                ((TextField) ventana.lookup("#campoNombre")).setText(NOMBRES[indice(codigos[0])]);
                casilla("#campoSeguimientoNuevo").setSelected(seguimiento);
                return ventana.obtenerNuevoTipo();
            });

            if (esperado.trim().equals("NULO")) {
                assertNull(datos, id);
            } else {
                assertEquals(new DatosTipoPrueba("Densitometría", seguimiento, null), datos, id);
            }
        }
    }

    private void comprobarHorario(String id, String entradas, String esperado) throws Exception {
        String[] codigos = entradas.trim().split(" ");
        int c = indice(codigos[1]);
        boolean conDuracion = codigos[2].equals("D1");
        DatosHorario datos = enHiloFx(() -> {
            ((TextField) ventana.lookup("#campoApertura")).setText(APERTURA[indice(codigos[0])]);
            ((TextField) ventana.lookup("#campoCierre")).setText(CIERRE[c]);
            duracion().setValue(conDuracion ? 60 : null);
            return ventana.obtenerHorario();
        });

        if (esperado.trim().equals("NULO")) {
            assertNull(datos, id);
        } else {
            assertEquals(new DatosHorario(LocalTime.of(9, 0), CIERRE_LEIDO[c], 60), datos, id);
        }
    }

    private static int indice(String codigo) {
        return Integer.parseInt(codigo.substring(1)) - 1;
    }

    private String texto(String id) {
        return ((TextField) ventana.lookup(id)).getText();
    }

    private CheckBox casilla(String id) {
        return (CheckBox) ventana.lookup(id);
    }

    @SuppressWarnings("unchecked")
    private TableView<TipoPrueba> tabla() {
        return (TableView<TipoPrueba>) ventana.lookup("#tablaTipos");
    }

    @SuppressWarnings("unchecked")
    private ComboBox<Integer> duracion() {
        return (ComboBox<Integer>) ventana.lookup("#campoDuracion");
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
