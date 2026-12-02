package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.cita.Cancelacion;
import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoCancelableException;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoCancelacion;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioCancelacionCitas;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class ControladorCancelacionCitasTest {

    private static final Cita CANCELADA = new Cita("CITA-SOL-001", "SOL-001", "FICTICIO-001",
            "Radiografía", LocalDateTime.of(2027, 1, 20, 9, 30), "SALA-RX-1", EstadoCita.CANCELADA);

    @Test
    void cancelacionCorrectaDevuelveMensajeConFechaYSala() {
        ServicioCancelacionCitas servicio = (id, motivo) ->
                new Cancelacion(CANCELADA, motivo, LocalDateTime.of(2027, 1, 10, 12, 0));

        ResultadoCancelacion resultado =
                new ControladorCancelacionCitas(servicio).cancelarCita("CITA-SOL-001", "Avería");

        assertTrue(resultado.correcto());
        assertEquals("Cita CITA-SOL-001 del 20/01/2027 09:30 en SALA-RX-1 cancelada.", resultado.mensaje());
    }

    @Test
    void errorDelModeloDevuelveSuMensaje() {
        ServicioCancelacionCitas servicio = (id, motivo) -> {
            throw new CitaNoCancelableException("La cita CITA-SOL-001 ya está cancelada.");
        };

        ResultadoCancelacion resultado =
                new ControladorCancelacionCitas(servicio).cancelarCita("CITA-SOL-001", "Avería");

        assertFalse(resultado.correcto());
        assertEquals("La cita CITA-SOL-001 ya está cancelada.", resultado.mensaje());
    }

    @Test
    void falloInternoNoMuestraElDetalle() {
        ServicioCancelacionCitas servicio = (id, motivo) -> {
            throw new IllegalStateException("No se pudo actualizar la cita.");
        };

        ResultadoCancelacion resultado =
                new ControladorCancelacionCitas(servicio).cancelarCita("CITA-SOL-001", "Avería");

        assertFalse(resultado.correcto());
        assertEquals(ControladorCancelacionCitas.ERROR_INTERNO, resultado.mensaje());
    }
}
