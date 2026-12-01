package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.informe.ClienteImagenes;
import es.uclm.esi.iso2.radiodiagnostico.informe.DatosImagen;
import es.uclm.esi.iso2.radiodiagnostico.informe.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.informe.ResultadoCreacionImagen;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaCrearImagen;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU17, unidades CA y CC, con vista y cliente falsos. Diseño: docs/testing/CdU17-diseno-pruebas.md
 * (4.5 y 7.3). Con dos variables, pairwise coincide con el producto cartesiano y contiene a each use.
 * Solo están los casos que no cubre {@link ControladorCrearImagenImplTest}.
 */
@DisplayName("CdU17 · ControladorCrearImagenImpl")
class ControladorCrearImagenImplCdU17Test {

    private static final DatosImagen V1 = new DatosImagen("INF-001", "12345678Z", "MED-001",
            "Radiografía", "torax.dcm", new byte[] {1, 2, 3});
    private static final IllegalArgumentException FALLO_K5 = new IllegalArgumentException("fallo no previsto");

    private final VistaFalsa vista = new VistaFalsa();
    private final ClienteFalso cliente = new ClienteFalso();

    @Nested
    @DisplayName("CA y CC · Each use")
    class EachUse {

        @Test
        @DisplayName("CA-PW-04 · Posible fallo PF-8: el cliente devuelve null")
        void posibleFalloPf8EachUse() {
            vista.datos = V1;
            cliente.respuesta = "K4";

            new ControladorCrearImagenImpl(vista, cliente).crearImagen();

            assertEquals(1, vista.errores.size());
            assertEquals(List.of(), vista.exitos);
            assertEquals(0, vista.limpiezas);
        }

        @Test
        @DisplayName("CA-PW-05: un fallo no previsto del cliente se propaga")
        void falloNoPrevistoEachUse() {
            vista.datos = V1;
            cliente.respuesta = "K5";

            assertSame(FALLO_K5, assertThrows(IllegalArgumentException.class,
                    () -> new ControladorCrearImagenImpl(vista, cliente).crearImagen()));
            assertEquals(List.of(), vista.exitos);
        }

        @Test
        @DisplayName("CC-PW-01: la vista es obligatoria")
        void vistaNulaEachUse() {
            assertThrows(NullPointerException.class, () -> new ControladorCrearImagenImpl(null, cliente));
        }

        @Test
        @DisplayName("CC-PW-02: el cliente es obligatorio")
        void clienteNuloEachUse() {
            assertThrows(NullPointerException.class, () -> new ControladorCrearImagenImpl(vista, null));
        }
    }

    @Nested
    @DisplayName("CA y CC · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("Datos incompletos: no se llama al cliente")
        @CsvSource({"CA-PW-06, K1", "CA-PW-08, K3", "CA-PW-09, K4", "CA-PW-10, K5"})
        void datosIncompletosPairwise(String id, String respuesta) {
            vista.datos = null;
            cliente.respuesta = respuesta;

            new ControladorCrearImagenImpl(vista, cliente).crearImagen();

            assertEquals(List.of(ControladorCrearImagenImpl.MENSAJE_DATOS_INCOMPLETOS), vista.errores, id);
            assertEquals(0, cliente.llamadas, id);
        }

        @Test
        @DisplayName("CC-PW-03: vista y cliente null")
        void ambosNulosPairwise() {
            assertThrows(NullPointerException.class, () -> new ControladorCrearImagenImpl(null, null));
        }
    }

    private static final class VistaFalsa implements VistaCrearImagen {

        DatosImagen datos;
        final List<String> exitos = new ArrayList<>();
        final List<String> errores = new ArrayList<>();
        int limpiezas;

        @Override
        public DatosImagen obtenerDatos() {
            return datos;
        }

        @Override
        public void mostrarExito(String mensaje) {
            exitos.add(mensaje);
        }

        @Override
        public void mostrarError(String mensaje) {
            errores.add(mensaje);
        }

        @Override
        public void limpiar() {
            limpiezas++;
        }
    }

    /** Responde según los códigos K1 a K5 del apartado 4.5 del diseño. */
    private static final class ClienteFalso implements ClienteImagenes {

        String respuesta;
        int llamadas;

        @Override
        public ResultadoCreacionImagen crearImagen(DatosImagen datos) {
            llamadas++;
            return switch (respuesta) {
                case "K1" -> new ResultadoCreacionImagen(true, "Imagen IMG-001 creada.");
                case "K2" -> new ResultadoCreacionImagen(false, "Formato no permitido.");
                case "K3" -> throw new ErrorComunicacionException("Sin conexión", null);
                case "K4" -> null;
                case "K5" -> throw FALLO_K5;
                default -> throw new IllegalArgumentException(respuesta);
            };
        }
    }
}
