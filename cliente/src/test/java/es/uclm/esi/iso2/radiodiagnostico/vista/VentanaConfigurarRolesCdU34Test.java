package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.rol.PermisoDisponible;
import es.uclm.esi.iso2.radiodiagnostico.rol.RolPermisos;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU34, unidades VR ({@code mostrarRoles}), VS ({@code obtenerRolSeleccionado}), VM ({@code marcarPermisos}
 * y {@code obtenerPermisosMarcados}) y VB (botones y lista) de {@link VentanaConfigurarRoles}.
 * Diseño: docs/testing/CdU34-diseno-pruebas.md. {@code mostrarExito} y {@code mostrarError} abren un diálogo
 * que bloquea y no se prueban aquí.
 */
@DisplayName("CdU34 · VentanaConfigurarRoles")
class VentanaConfigurarRolesCdU34Test {

    private static final List<PermisoDisponible> CATALOGO = List.of(
            new PermisoDisponible("CONSULTAR_CITAS", "Consultar sus citas"),
            new PermisoDisponible("SOLICITAR_PRUEBAS", "Solicitar pruebas"),
            new PermisoDisponible("AUDITAR_ACCESOS", "Auditar accesos"));
    private static final RolPermisos PACIENTE = new RolPermisos("PACIENTE", "Paciente", List.of("CONSULTAR_CITAS"));
    private static final RolPermisos MEDICO =
            new RolPermisos("MEDICO", "Médico", List.of("CONSULTAR_CITAS", "SOLICITAR_PRUEBAS"));

    private VentanaConfigurarRoles ventana;

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @BeforeEach
    void crearVentana() throws Exception {
        ventana = enHiloFx(() -> {
            VentanaConfigurarRoles v = new VentanaConfigurarRoles();
            v.mostrarRoles(List.of(PACIENTE, MEDICO), CATALOGO);
            return v;
        });
    }

    @Nested
    @DisplayName("VR, VS, VM y VB · Each use")
    class EachUse {

        @Test
        @DisplayName("VR-EU-01: una casilla por permiso, con su descripción y sin marcar")
        void unaCasillaPorPermiso() throws Exception {
            List<CheckBox> casillas = enHiloFx(VentanaConfigurarRolesCdU34Test.this::casillas);

            assertEquals(List.of("Consultar sus citas", "Solicitar pruebas", "Auditar accesos"),
                    casillas.stream().map(CheckBox::getText).toList());
            assertTrue(casillas.stream().noneMatch(CheckBox::isSelected));
        }

        @Test
        @DisplayName("VR-EU-02: la lista tiene los roles y ninguno elegido")
        void listaDeRoles() throws Exception {
            assertEquals(List.of(PACIENTE, MEDICO), enHiloFx(() -> List.copyOf(combo().getItems())));
            assertNull(enHiloFx(ventana::obtenerRolSeleccionado));
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("VS-EU-01 y VS-EU-02: obtenerRolSeleccionado devuelve el código, no el nombre")
        @CsvSource({"VS-EU-01, 0, PACIENTE", "VS-EU-02, 1, MEDICO"})
        void rolSeleccionado(String id, int posicion, String esperado) throws Exception {
            String rol = enHiloFx(() -> {
                combo().getSelectionModel().select(posicion);
                return ventana.obtenerRolSeleccionado();
            });

            assertEquals(esperado, rol, id);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("VM-EU-01 a VM-EU-04: marcar y leer los permisos")
        @CsvSource(delimiter = '|', value = {
                "VM-EU-01 | CONSULTAR_CITAS SOLICITAR_PRUEBAS AUDITAR_ACCESOS | CONSULTAR_CITAS SOLICITAR_PRUEBAS AUDITAR_ACCESOS",
                "VM-EU-02 | AUDITAR_ACCESOS CONSULTAR_CITAS | CONSULTAR_CITAS AUDITAR_ACCESOS",
                "VM-EU-03 | SOLICITAR_PRUEBAS VOLAR | SOLICITAR_PRUEBAS",
                "VM-EU-04 | | "})
        void marcarYLeer(String id, String marcar, String esperado) throws Exception {
            List<String> leidos = enHiloFx(() -> {
                ventana.marcarPermisos(lista(marcar));
                return ventana.obtenerPermisosMarcados();
            });

            assertEquals(lista(esperado), leidos, id);
        }

        @Test
        @DisplayName("VB-EU-01: cada botón y la lista llaman a su acción")
        void botones() throws Exception {
            AtomicInteger cambiar = new AtomicInteger();
            AtomicInteger guardar = new AtomicInteger();
            AtomicInteger restablecer = new AtomicInteger();

            enHiloFx(() -> {
                ventana.alCambiarRol(cambiar::incrementAndGet);
                ventana.alPulsarGuardar(guardar::incrementAndGet);
                ventana.alPulsarRestablecer(restablecer::incrementAndGet);
                combo().getSelectionModel().select(1);
                ((Button) ventana.lookup("#botonGuardarPermisos")).fire();
                ((Button) ventana.lookup("#botonRestablecerPermisos")).fire();
                return null;
            });

            assertEquals(1, cambiar.get());
            assertEquals(1, guardar.get());
            assertEquals(1, restablecer.get());
        }
    }

    @Nested
    @DisplayName("Conjetura de errores")
    class ConjeturaErrores {

        @Test
        @DisplayName("VE-01: marcar desmarca lo que estaba marcado antes")
        void marcarSustituye() throws Exception {
            List<String> leidos = enHiloFx(() -> {
                ventana.marcarPermisos(List.of("CONSULTAR_CITAS", "AUDITAR_ACCESOS"));
                ventana.marcarPermisos(List.of("SOLICITAR_PRUEBAS"));
                return ventana.obtenerPermisosMarcados();
            });

            assertEquals(List.of("SOLICITAR_PRUEBAS"), leidos);
        }

        @Test
        @DisplayName("VE-02: volver a mostrar los roles no duplica las casillas y quita la selección")
        void mostrarDosVeces() throws Exception {
            enHiloFx(() -> {
                combo().getSelectionModel().select(1);
                ventana.marcarPermisos(List.of("CONSULTAR_CITAS"));
                ventana.mostrarRoles(List.of(PACIENTE, MEDICO), CATALOGO);
                return null;
            });

            int casillas = enHiloFx(this::numeroDeCasillas);
            assertEquals(3, casillas);
            assertNull(enHiloFx(ventana::obtenerRolSeleccionado));
            assertTrue(enHiloFx(ventana::obtenerPermisosMarcados).isEmpty());
        }

        @Test
        @DisplayName("VE-03: la lista muestra el nombre del rol, no su código")
        void nombreDelRol() throws Exception {
            assertEquals("Médico", enHiloFx(() -> combo().getConverter().toString(MEDICO)));
            assertEquals("", enHiloFx(() -> combo().getConverter().toString(null)));
        }

        @Test
        @DisplayName("VE-04: catálogo vacío, sin casillas")
        void catalogoVacio() throws Exception {
            enHiloFx(() -> {
                ventana.mostrarRoles(List.of(), List.of());
                return null;
            });

            int casillas = enHiloFx(this::numeroDeCasillas);
            assertEquals(0, casillas);
            assertTrue(enHiloFx(ventana::obtenerPermisosMarcados).isEmpty());
        }

        private int numeroDeCasillas() {
            return casillas().size();
        }
    }

    @SuppressWarnings("unchecked")
    private ComboBox<RolPermisos> combo() {
        return (ComboBox<RolPermisos>) ventana.lookup("#comboRol");
    }

    private List<CheckBox> casillas() {
        return ((VBox) ventana.lookup("#casillasPermisos")).getChildren().stream()
                .map(nodo -> (CheckBox) nodo)
                .toList();
    }

    private static List<String> lista(String texto) {
        return texto == null ? List.of() : List.of(texto.split(" "));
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
