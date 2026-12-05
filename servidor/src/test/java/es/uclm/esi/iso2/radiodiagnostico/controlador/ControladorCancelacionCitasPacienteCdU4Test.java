package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import es.uclm.esi.iso2.radiodiagnostico.cita.Cancelacion;
import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoCancelableException;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosCancelacionInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoCancelacion;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioCancelacionCitasPaciente;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU4, unidades CP y CK. Diseño: docs/testing/CdU4-diseno-pruebas.md (4.2 y 7.2).
 * Con dos variables, pairwise coincide con el producto cartesiano y contiene a each use.
 */
@DisplayName("CdU4 · ControladorCancelacionCitasPaciente")
class ControladorCancelacionCitasPacienteCdU4Test {

    private static final Cita CANCELADA = new Cita("CITA-SOL-001", "SOL-001", "12345678Z",
            "Radiografía", LocalDateTime.of(2099, 1, 1, 9, 30), "SALA-RX-1", EstadoCita.CANCELADA);
    private static final String MENSAJE_EXITO =
            "Su cita CITA-SOL-001 del 01/01/2099 09:30 en SALA-RX-1 ha quedado cancelada.";
    private static final String MENSAJE_S2 = "El campo motivo es obligatorio.";
    private static final String MENSAJE_S3 = "No existe la cita CITA-SOL-999 para este paciente.";
    private static final String MENSAJE_S4 = "La cita CITA-SOL-001 ya está cancelada.";

    private final ServicioCancelacionCitasPaciente servicio = mock(ServicioCancelacionCitasPaciente.class);
    private final ControladorCancelacionCitasPaciente controlador =
            new ControladorCancelacionCitasPaciente(servicio);

    @Nested
    @DisplayName("CP y CK · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("Parámetros J1 con cada respuesta del servicio")
        @CsvSource(delimiter = '|', value = {
                "CP-PW-01 | S1 | CANCELADA",
                "CP-PW-02 | S2 | RECHAZO(" + MENSAJE_S2 + ")",
                "CP-PW-03 | S3 | RECHAZO(" + MENSAJE_S3 + ")",
                "CP-PW-04 | S4 | RECHAZO(" + MENSAJE_S4 + ")",
                "CP-PW-05 | S5 | ERROR_INTERNO",
                "CP-PW-06 | S6 | ERROR_INTERNO"})
        void respuestasDelServicioEachUse(String id, String respuesta, String esperado) {
            comprobar("J1", respuesta, esperado);
        }

        @Test
        @DisplayName("CK-EU-02: el servicio es obligatorio")
        void servicioNuloEachUse() {
            assertThrows(NullPointerException.class, () -> new ControladorCancelacionCitasPaciente(null));
        }
    }

    @Nested
    @DisplayName("CP · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("Parámetros null (el controlador no los mira)")
        @CsvSource(delimiter = '|', value = {
                "CP-PW-07 | S1 | CANCELADA",
                "CP-PW-08 | S2 | RECHAZO(" + MENSAJE_S2 + ")",
                "CP-PW-09 | S3 | RECHAZO(" + MENSAJE_S3 + ")",
                "CP-PW-10 | S4 | RECHAZO(" + MENSAJE_S4 + ")",
                "CP-PW-11 | S5 | ERROR_INTERNO",
                "CP-PW-12 | S6 | ERROR_INTERNO"})
        void parametrosNulosPairwise(String id, String respuesta, String esperado) {
            comprobar("J2", respuesta, esperado);
        }
    }

    /** Postcondición: el servicio se llama una vez con los parámetros recibidos. */
    private void comprobar(String parametros, String respuesta, String esperado) {
        String idCita = parametros.equals("J1") ? "CITA-SOL-001" : null;
        String dni = parametros.equals("J1") ? "12345678Z" : null;
        String motivo = parametros.equals("J1") ? "No puedo acudir ese día" : null;
        switch (respuesta) {
            case "S1" -> when(servicio.cancelarCita(idCita, dni, motivo)).thenReturn(
                    new Cancelacion(CANCELADA, "No puedo acudir ese día", LocalDateTime.of(2026, 12, 3, 10, 0)));
            case "S2" -> when(servicio.cancelarCita(idCita, dni, motivo))
                    .thenThrow(new DatosCancelacionInvalidosException(MENSAJE_S2));
            case "S3" -> when(servicio.cancelarCita(idCita, dni, motivo))
                    .thenThrow(new CitaNoEncontradaException(MENSAJE_S3));
            case "S4" -> when(servicio.cancelarCita(idCita, dni, motivo))
                    .thenThrow(new CitaNoCancelableException(MENSAJE_S4));
            case "S5" -> when(servicio.cancelarCita(idCita, dni, motivo))
                    .thenThrow(new IllegalStateException("detalle interno"));
            case "S6" -> when(servicio.cancelarCita(idCita, dni, motivo))
                    .thenThrow(new NullPointerException("detalle interno"));
            default -> throw new IllegalArgumentException(respuesta);
        }

        ResultadoCancelacion resultado = controlador.cancelarCita(idCita, dni, motivo);

        switch (esperado) {
            case "CANCELADA" -> assertEquals(new ResultadoCancelacion(true, MENSAJE_EXITO), resultado);
            case "ERROR_INTERNO" -> {
                assertEquals(new ResultadoCancelacion(false, ControladorCancelacionCitasPaciente.ERROR_INTERNO),
                        resultado);
                assertFalse(resultado.mensaje().contains("detalle interno"));
            }
            default -> assertEquals(new ResultadoCancelacion(false,
                    esperado.substring("RECHAZO(".length(), esperado.length() - 1)), resultado);
        }
        verify(servicio).cancelarCita(idCita, dni, motivo);
    }
}
