package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.estadisticas.ClienteEstadisticas;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.Estadisticas;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.PuntuacionMedia;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.PuntuacionMedico;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.ResultadoEstadisticas;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaEstadisticas;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU36 · ControladorEstadisticasImpl")
class ControladorEstadisticasImplCdU36Test {

    @Nested
    @DisplayName("Each use")
    class EachUse {

        @Test
        @DisplayName("CC-EU-01: dependencias obligatorias")
        void rechazaDependenciasNulas() {
            assertThrows(NullPointerException.class,
                    () -> new ControladorEstadisticasImpl(null, new FakeCliente()));
            assertThrows(NullPointerException.class,
                    () -> new ControladorEstadisticasImpl(new FakeVista(), null));
        }

        @Test
        @DisplayName("CC-EU-02: presenta estadísticas y apaga el indicador")
        void presentaEstadisticas() {
            FakeVista vista = new FakeVista();
            FakeCliente cliente = new FakeCliente();
            cliente.resultado = new ResultadoEstadisticas(true, "ok", estadisticas());

            controlador(vista, cliente).cargarEstadisticas();

            assertEquals(List.of("cargando:true", "estadisticas", "cargando:false"), vista.eventos);
            assertEquals(estadisticas(), vista.estadisticas);
        }

        @Test
        @DisplayName("CC-EU-03: respuesta null muestra error genérico")
        void respuestaNula() {
            FakeVista vista = new FakeVista();
            controlador(vista, new FakeCliente()).cargarEstadisticas();

            assertEquals(List.of("cargando:true", "error:" + ControladorEstadisticasImpl.MENSAJE_SIN_CONEXION,
                    "cargando:false"), vista.eventos);
        }

        @Test
        @DisplayName("CC-EU-04: respuesta incorrecta muestra su mensaje")
        void respuestaIncorrecta() {
            FakeVista vista = new FakeVista();
            FakeCliente cliente = new FakeCliente();
            cliente.resultado = new ResultadoEstadisticas(false, "fallo informado", null);

            controlador(vista, cliente).cargarEstadisticas();

            assertEquals("error:fallo informado", vista.eventos.get(1));
            assertEquals("cargando:false", vista.eventos.get(2));
        }

        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu36/controlador-cliente-mensajes.csv",
                delimiter = '|', numLinesToSkip = 1)
        @DisplayName("CC-EU-05a..c: mensaje ausente usa mensaje de conexión")
        void mensajeAusente(String id, String tokenMensaje, String mensajeEsperado) {
            FakeVista vista = new FakeVista();
            FakeCliente cliente = new FakeCliente();
            cliente.resultado = new ResultadoEstadisticas(false, mensaje(tokenMensaje), null);

            controlador(vista, cliente).cargarEstadisticas();

            assertEquals("error:" + mensajeEsperado, vista.eventos.get(1), id);
        }

        @Test
        @DisplayName("CC-EU-07: resultado correcto sin estadísticas muestra error genérico")
        void correctoSinEstadisticas() {
            FakeVista vista = new FakeVista();
            FakeCliente cliente = new FakeCliente();
            cliente.resultado = new ResultadoEstadisticas(true, " ", null);

            controlador(vista, cliente).cargarEstadisticas();

            assertEquals("error:" + ControladorEstadisticasImpl.MENSAJE_SIN_CONEXION,
                    vista.eventos.get(1));
        }

        @Test
        @DisplayName("CC-EU-05: error de comunicación muestra mensaje genérico")
        void errorComunicacion() {
            FakeVista vista = new FakeVista();
            FakeCliente cliente = new FakeCliente();
            cliente.fallo = new ErrorComunicacionException("sin red", null);

            controlador(vista, cliente).cargarEstadisticas();

            assertEquals(List.of("cargando:true", "error:" + ControladorEstadisticasImpl.MENSAJE_SIN_CONEXION,
                    "cargando:false"), vista.eventos);
        }

        @Test
        @DisplayName("CC-CE-01: siempre apaga la carga ante una excepción inesperada")
        void apagaCargaSiFallaOtraExcepcion() {
            FakeVista vista = new FakeVista();
            FakeCliente cliente = new FakeCliente();
            cliente.fallo = new IllegalStateException("inesperado");

            assertThrows(IllegalStateException.class, () -> controlador(vista, cliente).cargarEstadisticas());

            assertEquals(List.of("cargando:true", "cargando:false"), vista.eventos);
        }
    }

    @Nested
    @DisplayName("Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu36/controlador-cliente-pairwise.csv",
                delimiter = '|', numLinesToSkip = 1)
        @DisplayName("CC-PW-01..04: resultado de cliente y estado de vista")
        void combinaResultadoYVista(String id, String tokenCorrecto, String tokenEstadisticas,
                                    String tokenMensaje, String salidaEsperada) {
            FakeVista vista = new FakeVista();
            FakeCliente cliente = new FakeCliente();
            if (!"NULO".equals(tokenCorrecto)) {
                cliente.resultado = new ResultadoEstadisticas(
                        "SI".equals(tokenCorrecto), mensaje(tokenMensaje),
                        "PRESENTES".equals(tokenEstadisticas) ? estadisticas() : null);
            }

            controlador(vista, cliente).cargarEstadisticas();

            assertEquals("cargando:true", vista.eventos.get(0), id);
            assertEquals(salidaEsperada, vista.eventos.get(1), id);
            assertEquals("cargando:false", vista.eventos.get(2), id);
        }
    }

    private static String mensaje(String token) {
        return switch (token) {
            case "NULO" -> null;
            case "VACIO" -> "";
            case "BLANCO" -> "   ";
            default -> "mensaje informado";
        };
    }

    private static ControladorEstadisticasImpl controlador(FakeVista vista, FakeCliente cliente) {
        return new ControladorEstadisticasImpl(vista, cliente);
    }

    private static Estadisticas estadisticas() {
        return new Estadisticas(2, 1, 1, Map.of(), 3, 1, 1, 1, 0,
                List.of(new PuntuacionMedico("12345678Z", 4.0, 4.0, 4.0, 4.0, 4.0, 1)),
                new PuntuacionMedia(4.0, 4.0, 4.0, 4.0, 4.0, 1), List.of());
    }

    private static final class FakeCliente implements ClienteEstadisticas {
        private ResultadoEstadisticas resultado;
        private RuntimeException fallo;

        @Override
        public ResultadoEstadisticas getEstadisticas() {
            if (fallo != null) {
                throw fallo;
            }
            return resultado;
        }
    }

    private static final class FakeVista implements VistaEstadisticas {
        private final List<String> eventos = new ArrayList<>();
        private Estadisticas estadisticas;

        @Override
        public void mostrarEstadisticas(Estadisticas resultado) {
            eventos.add("estadisticas");
            estadisticas = resultado;
        }

        @Override
        public void mostrarCargando(boolean cargando) {
            eventos.add("cargando:" + cargando);
        }

        @Override
        public void mostrarError(String mensaje) {
            eventos.add("error:" + mensaje);
        }
    }
}
