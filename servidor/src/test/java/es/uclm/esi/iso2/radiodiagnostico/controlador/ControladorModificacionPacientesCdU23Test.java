package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import es.uclm.esi.iso2.radiodiagnostico.paciente.DatosInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.paciente.DatosModificacionPaciente;
import es.uclm.esi.iso2.radiodiagnostico.paciente.Paciente;
import es.uclm.esi.iso2.radiodiagnostico.paciente.PacienteNoEncontradoException;
import es.uclm.esi.iso2.radiodiagnostico.paciente.ResultadoPaciente;
import es.uclm.esi.iso2.radiodiagnostico.paciente.ServicioModificacionPacientes;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU23, unidades CM ({@code consultar} y {@code modificar}) y CK. Diseño:
 * docs/testing/CdU23-diseno-pruebas.md (4.4 y 7.2): producto cartesiano de operación × parámetros ×
 * respuesta del servicio.
 */
@DisplayName("CdU23 · ControladorModificacionPacientes")
class ControladorModificacionPacientesCdU23Test {

    private static final Paciente PACIENTE =
            new Paciente("12345678Z", "Lucía", "García López", LocalDate.of(1990, 5, 10), "600111222");
    private static final DatosModificacionPaciente DATOS =
            new DatosModificacionPaciente("Lucía", "García López", LocalDate.of(1990, 5, 10), "600111222");
    private static final String MENSAJE_S2 = "El campo nombre es obligatorio.";
    private static final String MENSAJE_S3 = "No existe ningún paciente con el DNI 00000000T.";

    private final ServicioModificacionPacientes servicio = mock(ServicioModificacionPacientes.class);
    private final ControladorModificacionPacientes controlador = new ControladorModificacionPacientes(servicio);

    @Nested
    @DisplayName("CM y CK · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("Parámetros J1 con cada respuesta del servicio")
        @CsvSource({"CM-PW-01, consultar, S1", "CM-PW-02, consultar, S2", "CM-PW-03, consultar, S3",
                "CM-PW-04, consultar, S4", "CM-PW-05, consultar, S5",
                "CM-PW-11, modificar, S1", "CM-PW-12, modificar, S2", "CM-PW-13, modificar, S3",
                "CM-PW-14, modificar, S4", "CM-PW-15, modificar, S5"})
        void respuestasEachUse(String id, String operacion, String respuesta) {
            comprobar(id, operacion, "J1", respuesta);
        }

        @Test
        @DisplayName("CK-EU-02: el servicio es obligatorio")
        void servicioNuloEachUse() {
            assertThrows(NullPointerException.class, () -> new ControladorModificacionPacientes(null));
        }
    }

    @Nested
    @DisplayName("CM · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("Parámetros null (el controlador no los mira)")
        @CsvSource({"CM-PW-06, consultar, S1", "CM-PW-07, consultar, S2", "CM-PW-08, consultar, S3",
                "CM-PW-09, consultar, S4", "CM-PW-10, consultar, S5",
                "CM-PW-16, modificar, S1", "CM-PW-17, modificar, S2", "CM-PW-18, modificar, S3",
                "CM-PW-19, modificar, S4", "CM-PW-20, modificar, S5"})
        void parametrosNulosPairwise(String id, String operacion, String respuesta) {
            comprobar(id, operacion, "J2", respuesta);
        }
    }

    /** Postcondición: el servicio se llama una vez con los parámetros recibidos. */
    private void comprobar(String id, String operacion, String parametros, String respuesta) {
        String dni = parametros.equals("J1") ? "12345678Z" : null;
        DatosModificacionPaciente datos = parametros.equals("J1") ? DATOS : null;
        boolean consultar = operacion.equals("consultar");
        RuntimeException error = switch (respuesta) {
            case "S1" -> null;
            case "S2" -> new DatosInvalidosException(MENSAJE_S2);
            case "S3" -> new PacienteNoEncontradoException(MENSAJE_S3);
            case "S4" -> new IllegalStateException("detalle interno");
            case "S5" -> new NullPointerException("detalle interno");
            default -> throw new IllegalArgumentException(respuesta);
        };
        if (consultar) {
            if (error == null) {
                when(servicio.consultar(dni)).thenReturn(PACIENTE);
            } else {
                when(servicio.consultar(dni)).thenThrow(error);
            }
        } else if (error == null) {
            when(servicio.modificar(dni, datos)).thenReturn(PACIENTE);
        } else {
            when(servicio.modificar(dni, datos)).thenThrow(error);
        }

        ResultadoPaciente resultado = consultar ? controlador.consultar(dni) : controlador.modificar(dni, datos);

        ResultadoPaciente esperado = switch (respuesta) {
            case "S1" -> new ResultadoPaciente(true, false, consultar
                    ? "Paciente Lucía García López."
                    : "Datos del paciente Lucía García López (DNI 12345678Z) modificados.", PACIENTE);
            case "S2" -> new ResultadoPaciente(false, false, MENSAJE_S2, null);
            case "S3" -> new ResultadoPaciente(false, true, MENSAJE_S3, null);
            default -> new ResultadoPaciente(false, false, ControladorModificacionPacientes.ERROR_INTERNO, null);
        };
        assertEquals(esperado, resultado, id);
        assertFalse(resultado.mensaje().contains("detalle interno"), id);
        if (consultar) {
            verify(servicio).consultar(dni);
        } else {
            verify(servicio).modificar(dni, datos);
        }
    }
}
