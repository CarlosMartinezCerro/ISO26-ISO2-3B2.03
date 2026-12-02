package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteCancelacionCitas;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosCancelacionCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoCancelacion;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaCancelarCita;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas del controlador del cliente del CdU27 diseñadas en
 * {@code docs/testing/CdU27-diseno-pruebas.md} (unidades KN y KK).
 * Columnas esperadas: llamadas al servidor, preguntas de confirmación, mensaje de éxito,
 * mensaje de error y si se limpia el formulario ({@code -} = nada).
 */
@DisplayName("CdU27 · Controlador de cancelar cita (cliente)")
class ControladorCancelarCitaImplCdU27Test {

    private static final DatosCancelacionCita DATOS =
            new DatosCancelacionCita("CITA-SOL-001", "Avería del equipo");

    @Nested
    @DisplayName("KN · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0} · {1} {2} {3}")
        @CsvSource(delimiter = '|', value = {
                "KN-PW-01 | V1 | C1 | R1 | 1 | 1 | Cita cancelada. | -                    | true",
                "KN-PW-02 | V1 | C1 | R2 | 1 | 1 | -               | La cita ya está cancelada. | false",
                "KN-PW-03 | V1 | C1 | R3 | 1 | 1 | -               | SIN_CONEXION         | false",
                "KN-PW-04 | V1 | C1 | R4 | 1 | 1 | -               | SIN_CONEXION         | false",
                "KN-PW-05 | V2 | C2 | R1 | 0 | 0 | -               | DATOS_INCOMPLETOS    | false",
                "KN-PW-06 | V2 | C2 | R2 | 0 | 0 | -               | DATOS_INCOMPLETOS    | false",
                "KN-PW-07 | V1 | C2 | R3 | 0 | 1 | -               | -                    | false",
                "KN-PW-08 | V2 | C2 | R4 | 0 | 0 | -               | DATOS_INCOMPLETOS    | false",
                "KN-PW-09 | V2 | C1 | R3 | 0 | 0 | -               | DATOS_INCOMPLETOS    | false",
        })
        @DisplayName("KN · pairwise de V × C × R (apartado 7.2)")
        void pairwise(String id, String datos, String confirma, String respuesta, int llamadas,
                      int preguntas, String exito, String error, boolean limpiado) {
            VistaFalsa vista = new VistaFalsa(datos.equals("V1") ? DATOS : null, confirma.equals("C1"));
            ClienteFalso cliente = new ClienteFalso(respuesta);

            new ControladorCancelarCitaImpl(vista, cliente).cancelarCita();

            assertEquals(llamadas, cliente.llamadas, id + ": llamadas al servidor");
            assertEquals(preguntas, vista.preguntas, id + ": preguntas de confirmación");
            assertEquals(exito, vista.exito, id + ": éxito");
            assertEquals(mensaje(error), vista.error, id + ": error");
            assertEquals(limpiado, vista.limpiado, id + ": limpiar");
        }
    }

    @Nested
    @DisplayName("KK · Each use (constructores)")
    class Constructores {

        @Test
        @DisplayName("KK-EU-01 · sin vista se rechaza")
        void sinVista() {
            assertThrows(NullPointerException.class,
                    () -> new ControladorCancelarCitaImpl(null, new ClienteFalso("R1")));
        }

        @Test
        @DisplayName("KK-EU-02 · sin cliente se rechaza")
        void sinCliente() {
            assertThrows(NullPointerException.class,
                    () -> new ControladorCancelarCitaImpl(new VistaFalsa(DATOS, true), null));
        }
    }

    private static String mensaje(String codigo) {
        return switch (codigo) {
            case "-" -> "-";
            case "SIN_CONEXION" -> ControladorCancelarCitaImpl.MENSAJE_SIN_CONEXION;
            case "DATOS_INCOMPLETOS" -> ControladorCancelarCitaImpl.MENSAJE_DATOS_INCOMPLETOS;
            default -> codigo;
        };
    }

    private static final class VistaFalsa implements VistaCancelarCita {
        private final DatosCancelacionCita datos;
        private final boolean confirma;
        int preguntas;
        String exito = "-";
        String error = "-";
        boolean limpiado;

        VistaFalsa(DatosCancelacionCita datos, boolean confirma) {
            this.datos = datos;
            this.confirma = confirma;
        }

        @Override
        public DatosCancelacionCita obtenerDatos() {
            return datos;
        }

        @Override
        public boolean confirmarCancelacion(String idCita) {
            preguntas++;
            return confirma;
        }

        @Override
        public void mostrarExito(String mensaje) {
            exito = mensaje;
        }

        @Override
        public void mostrarError(String mensaje) {
            error = mensaje;
        }

        @Override
        public void limpiar() {
            limpiado = true;
        }
    }

    private static final class ClienteFalso implements ClienteCancelacionCitas {
        private final String respuesta;
        int llamadas;

        ClienteFalso(String respuesta) {
            this.respuesta = respuesta;
        }

        @Override
        public ResultadoCancelacion cancelarCita(DatosCancelacionCita datos) {
            llamadas++;
            return switch (respuesta) {
                case "R1" -> new ResultadoCancelacion(true, "Cita cancelada.");
                case "R2" -> new ResultadoCancelacion(false, "La cita ya está cancelada.");
                case "R3" -> null;
                case "R4" -> throw new ErrorComunicacionException("Servidor no disponible", new java.io.IOException());
                default -> throw new IllegalArgumentException(respuesta);
            };
        }
    }
}
