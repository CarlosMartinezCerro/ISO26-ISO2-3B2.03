package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteConfirmacionCitas;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosConfirmacionCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoConfirmacion;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaConfirmarCita;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU2, unidades CA y CC, con vista y cliente falsos. Diseño: docs/testing/CdU2-diseno-pruebas.md
 * (4.4 y 7.2). Con dos variables, pairwise coincide con el producto cartesiano y contiene a each use.
 * Solo están los casos que no cubre {@link ControladorConfirmarCitaImplTest}.
 */
@DisplayName("CdU2 · ControladorConfirmarCitaImpl")
class ControladorConfirmarCitaImplCdU2Test {

    private static final DatosConfirmacionCita V1 = new DatosConfirmacionCita("CITA-SOL-001", "12345678Z");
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

            new ControladorConfirmarCitaImpl(vista, cliente).confirmarCita();

            assertEquals(1, vista.errores.size());
            assertEquals(List.of(), vista.exitos);
        }

        @Test
        @DisplayName("CA-PW-05: un fallo no previsto del cliente se propaga")
        void falloNoPrevistoEachUse() {
            vista.datos = V1;
            cliente.respuesta = "K5";

            assertSame(FALLO_K5, assertThrows(IllegalArgumentException.class,
                    () -> new ControladorConfirmarCitaImpl(vista, cliente).confirmarCita()));
            assertEquals(List.of(), vista.exitos);
        }

        @Test
        @DisplayName("CC-PW-01: la vista es obligatoria")
        void vistaNulaEachUse() {
            assertThrows(NullPointerException.class, () -> new ControladorConfirmarCitaImpl(null, cliente));
        }

        @Test
        @DisplayName("CC-PW-02: el cliente es obligatorio")
        void clienteNuloEachUse() {
            assertThrows(NullPointerException.class, () -> new ControladorConfirmarCitaImpl(vista, null));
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

            new ControladorConfirmarCitaImpl(vista, cliente).confirmarCita();

            assertEquals(List.of(ControladorConfirmarCitaImpl.MENSAJE_DATOS_INCOMPLETOS), vista.errores, id);
            assertEquals(0, cliente.llamadas, id);
        }

        @Test
        @DisplayName("CC-PW-03: vista y cliente null")
        void ambosNulosPairwise() {
            assertThrows(NullPointerException.class, () -> new ControladorConfirmarCitaImpl(null, null));
        }
    }

    private static final class VistaFalsa implements VistaConfirmarCita {

        DatosConfirmacionCita datos;
        final List<String> exitos = new ArrayList<>();
        final List<String> errores = new ArrayList<>();

        @Override
        public DatosConfirmacionCita obtenerDatos() {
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
    }

    /** Responde según los códigos K1 a K5 del apartado 4.4 del diseño. */
    private static final class ClienteFalso implements ClienteConfirmacionCitas {

        String respuesta;
        int llamadas;

        @Override
        public ResultadoConfirmacion confirmarCita(DatosConfirmacionCita datos) {
            llamadas++;
            return switch (respuesta) {
                case "K1" -> new ResultadoConfirmacion(true, "Cita confirmada.");
                case "K2" -> new ResultadoConfirmacion(false, "La cita ya está CONFIRMADA.");
                case "K3" -> throw new ErrorComunicacionException("Sin conexión", null);
                case "K4" -> null;
                case "K5" -> throw FALLO_K5;
                default -> throw new IllegalArgumentException(respuesta);
            };
        }
    }
}
