package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.cita.Cancelacion;
import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoCancelableException;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosCancelacionInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoCancelacion;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioCancelacionCitas;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas del controlador del servidor del CdU27 diseñadas en
 * {@code docs/testing/CdU27-diseno-pruebas.md} (unidades CN y CC).
 */
@DisplayName("CdU27 · Controlador de cancelación de citas (servidor)")
class ControladorCancelacionCitasCdU27Test {

    private static final String MOTIVO = "Avería del equipo";

    @Nested
    @DisplayName("CN y CC · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0} · servicio {1} → {2}")
        @CsvSource(delimiter = '|', value = {
                "CN-EU-01 | J1 | true  | Cita CITA-SOL-001 del 20/01/2027 09:30 en SALA-RX-1 cancelada.",
                "CN-EU-02 | J2 | false | El campo motivo es obligatorio.",
                "CN-EU-03 | J3 | false | No existe la cita CITA-SOL-999.",
                "CN-EU-04 | J4 | false | La cita CITA-SOL-001 ya está cancelada.",
                "CN-EU-05 | J5 | false | " + ControladorCancelacionCitas.ERROR_INTERNO,
                "CN-EU-06 | J6 | false | " + ControladorCancelacionCitas.ERROR_INTERNO,
        })
        @DisplayName("CN · cada respuesta del servicio (apartado 6.2)")
        void respuestaDelServicio(String id, String respuesta, boolean correcto, String mensaje) {
            ResultadoCancelacion resultado = new ControladorCancelacionCitas(servicio(respuesta,
                    LocalDateTime.of(2027, 1, 20, 9, 30))).cancelarCita("CITA-SOL-001", MOTIVO);

            assertEquals(new ResultadoCancelacion(correcto, mensaje), resultado, id);
        }

        @Test
        @DisplayName("CN-VL-01 · la fecha del mensaje lleva ceros a la izquierda (05/03/2027 08:05)")
        void fechaConCeros() {
            ResultadoCancelacion resultado = new ControladorCancelacionCitas(servicio("J1",
                    LocalDateTime.of(2027, 3, 5, 8, 5))).cancelarCita("CITA-SOL-001", MOTIVO);

            assertEquals("Cita CITA-SOL-001 del 05/03/2027 08:05 en SALA-RX-1 cancelada.", resultado.mensaje());
        }

        @Test
        @DisplayName("CC-EU-01 · sin servicio se rechaza")
        void sinServicio() {
            assertThrows(NullPointerException.class, () -> new ControladorCancelacionCitas(null));
        }
    }

    /** Servicio falso que responde según el código J del apartado 4.4. */
    private static ServicioCancelacionCitas servicio(String respuesta, LocalDateTime fecha) {
        return (idCita, motivo) -> switch (respuesta) {
            case "J1" -> new Cancelacion(new Cita(idCita, "SOL-001", "12345678Z", "TAC", fecha,
                    "SALA-RX-1", EstadoCita.CANCELADA), motivo, LocalDateTime.of(2027, 1, 10, 12, 0));
            case "J2" -> throw new DatosCancelacionInvalidosException("El campo motivo es obligatorio.");
            case "J3" -> throw new CitaNoEncontradaException("No existe la cita CITA-SOL-999.");
            case "J4" -> throw new CitaNoCancelableException("La cita CITA-SOL-001 ya está cancelada.");
            case "J5" -> throw new IllegalStateException("No se pudo actualizar la cita.");
            case "J6" -> throw new IllegalArgumentException("Fallo inesperado del repositorio.");
            default -> throw new AssertionError(respuesta);
        };
    }
}
