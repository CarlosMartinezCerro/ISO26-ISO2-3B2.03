package es.uclm.esi.iso2.radiodiagnostico.auditoria;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("CdU35 · EventoAuditoria")
class EventoAuditoriaTest {
    @Test
    @DisplayName("EA-EU-01: permite actor y rol desconocidos")
    void actorDesconocidoEsRepresentable() {
        EventoAuditoria evento = EventoAuditoria.crear("op", Instant.EPOCH, null,
                "CONSULTAR", "PACIENTE", null, ResultadoAuditoria.EXITOSA, "consulta realizada");

        assertNull(evento.actor());
        assertNull(evento.rolActor());
        assertEquals("op", evento.idOperacion());
        assertEquals(Instant.EPOCH, evento.instante());
    }

    @Test
    @DisplayName("EA-CE-01: rechaza una acción vacía")
    void accionObligatoria() {
        assertThrows(IllegalArgumentException.class, () -> new EventoAuditoria(
                "id", "op", Instant.EPOCH, null, null, " ", "PACIENTE", null,
                ResultadoAuditoria.ERROR, null));
    }

    @Test
    @DisplayName("EA-CE-02: no admite detalle que pueda contener texto ilimitado")
    void limitaDetalle() {
        assertThrows(IllegalArgumentException.class, () -> new EventoAuditoria(
                "id", "op", Instant.EPOCH, null, null, "CONSULTAR", "PACIENTE", null,
                ResultadoAuditoria.ERROR, "x".repeat(501)));
    }
}
