package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.DatosCambioPrioridad;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudPrueba;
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
 * CdU30, unidades VF, VD, VS y VB. Diseño: docs/testing/CdU30-diseno-pruebas.md (apartado 4.10).
 * Si no hay pantalla, los tests se omiten. Datos ficticios (RGPD).
 */
@DisplayName("CdU30 · VentanaGestionarPrioridades")
class VentanaGestionarPrioridadesCdU30Test {

    private static final SolicitudPrueba SOLICITUD = new SolicitudPrueba("SOL-001", "FICTICIO-001", "00000001R",
            "Radiografía", "URGENTE", "PENDIENTE", LocalDateTime.of(2026, 12, 1, 10, 0));
    private static final String[] MOTIVOS = {"Empeoramiento", " Empeoramiento ", "", " "};

    private VentanaGestionarPrioridades ventana;

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @BeforeEach
    void crearVentana() throws Exception {
        ventana = enHiloFx(() -> {
            VentanaGestionarPrioridades nueva = new VentanaGestionarPrioridades();
            nueva.mostrarSolicitudes(List.of(SOLICITUD));
            return nueva;
        });
    }

    @Nested
    @DisplayName("VF, VD, VS y VB · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VF-EU-01 a VF-EU-04")
        @CsvSource(delimiter = '|', value = {
                "VF-EU-01 = VF-DC-01 = VF-MC-01 | Todas | ",
                "VF-EU-02 = VF-DC-02 = VF-MC-02 | URGENTE | URGENTE",
                "VF-EU-03 | PREFERENTE | PREFERENTE",
                "VF-EU-04 | ORDINARIO | ORDINARIO"})
        void filtroEachUse(String id, String opcion, String esperado) throws Exception {
            String leido = enHiloFx(() -> {
                filtro().setValue(opcion);
                return ventana.obtenerFiltro();
            });

            assertEquals(esperado, leido, id);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("VD-EU-01 a VD-EU-06")
        @CsvSource(delimiter = '|', value = {
                "VD-EU-01 = VD-PW-01 = VD-DC-02 = VD-MC-04 | S1 P1 M1 | DATOS",
                "VD-EU-02 | S1 P1 M2 | DATOS",
                "VD-EU-03 = VD-DC-01 = VD-MC-01 | S2 P1 M1 | NULO",
                "VD-EU-04 = VD-MC-02 | S1 P2 M1 | NULO",
                "VD-EU-05 = VD-PW-05 = VD-MC-03 | S1 P1 M3 | NULO",
                "VD-EU-06 = VD-PW-07 | S1 P1 M4 | NULO"})
        void datosCambioEachUse(String id, String entradas, String esperado) throws Exception {
            comprobarDatos(id, entradas, esperado);
        }

        @Test
        @DisplayName("VS-EU-01: lista vacía")
        void listaVacia() throws Exception {
            assertEquals(0, (int) enHiloFx(() -> {
                ventana.mostrarSolicitudes(List.of());
                return tabla().getItems().size();
            }));
        }

        @Test
        @DisplayName("VS-EU-02 = VS-DC-02: una solicitud con fecha")
        void unaSolicitudConFecha() throws Exception {
            assertEquals(List.of("SOL-001", "FICTICIO-001", "Radiografía", "URGENTE", "01/12/2026 10:00", "PENDIENTE"),
                    fila(SOLICITUD));
        }

        @Test
        @DisplayName("VS-EU-03 = VS-DC-01: sin fecha")
        void sinFecha() throws Exception {
            assertEquals("", fila(new SolicitudPrueba("SOL-001", "FICTICIO-001", "00000001R", "Radiografía", "URGENTE",
                    "PENDIENTE", null)).get(4));
        }

        @Test
        @DisplayName("VS-EU-04: minutos de una cifra")
        void minutosDeUnaCifra() throws Exception {
            assertEquals("01/12/2026 09:05", fila(new SolicitudPrueba("SOL-001", "FICTICIO-001", "00000001R",
                    "Radiografía", "URGENTE", "PENDIENTE", LocalDateTime.of(2026, 12, 1, 9, 5))).get(4));
        }

        @Test
        @DisplayName("VB-EU-01 y VB-EU-02: botones")
        void botones() throws Exception {
            AtomicInteger consultas = new AtomicInteger();
            AtomicInteger cambios = new AtomicInteger();
            enHiloFx(() -> {
                ventana.alPulsarConsultar(consultas::incrementAndGet);
                ventana.alPulsarCambiar(cambios::incrementAndGet);
                ((Button) ventana.lookup("#botonConsultar")).fire();
                return null;
            });
            assertEquals(1, consultas.get(), "VB-EU-01");
            assertEquals(0, cambios.get(), "VB-EU-01: solo la acción de consultar");
            enHiloFx(() -> {
                ((Button) ventana.lookup("#botonCambiar")).fire();
                return null;
            });
            assertEquals(1, cambios.get(), "VB-EU-02");
            assertEquals(1, consultas.get(), "VB-EU-02: solo la acción de cambiar");
        }
    }

    @Nested
    @DisplayName("VD · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VD-PW-01 a VD-PW-08")
        @CsvFileSource(resources = "/cdu30/vd-pairwise.csv", delimiter = '|')
        void datosCambioPairwise(String id, String entradas, String esperado) throws Exception {
            comprobarDatos(id, entradas, esperado);
        }
    }

    /** S: selección; P: nueva prioridad; M: motivo (apartado 4.10). */
    private void comprobarDatos(String id, String entradas, String esperado) throws Exception {
        String[] codigos = entradas.trim().split(" ");
        DatosCambioPrioridad datos = enHiloFx(() -> {
            if (codigos[0].equals("S1")) {
                tabla().getSelectionModel().select(0);
            } else {
                tabla().getSelectionModel().clearSelection();
            }
            prioridad().setValue(codigos[1].equals("P1") ? "URGENTE" : null);
            ((TextField) ventana.lookup("#campoMotivo")).setText(MOTIVOS[Integer.parseInt(codigos[2].substring(1)) - 1]);
            return ventana.obtenerDatosCambio();
        });

        if (esperado.trim().equals("NULO")) {
            assertNull(datos, id);
        } else {
            assertEquals(new DatosCambioPrioridad("SOL-001", "URGENTE", "Empeoramiento"), datos, id);
        }
    }

    private List<Object> fila(SolicitudPrueba solicitud) throws Exception {
        return enHiloFx(() -> {
            ventana.mostrarSolicitudes(List.of(solicitud));
            return tabla().getColumns().stream().<Object>map(columna -> columna.getCellData(0)).toList();
        });
    }

    @SuppressWarnings("unchecked")
    private TableView<SolicitudPrueba> tabla() {
        return (TableView<SolicitudPrueba>) ventana.lookup("#tablaSolicitudes");
    }

    @SuppressWarnings("unchecked")
    private ComboBox<String> filtro() {
        return (ComboBox<String>) ventana.lookup("#campoFiltro");
    }

    @SuppressWarnings("unchecked")
    private ComboBox<String> prioridad() {
        return (ComboBox<String>) ventana.lookup("#campoPrioridad");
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
