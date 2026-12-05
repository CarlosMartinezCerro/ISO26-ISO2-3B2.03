package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

class SolicitudRepositorioEnMemoriaCdU15Test {
    @Test
    @DisplayName("RM-EU-01")
    void buscaPorMedicoYOmiteRegistrosHistoricosSinPropietario() {
        SolicitudRepositorioEnMemoria repo = new SolicitudRepositorioEnMemoria();
        SolicitudPrueba propia = new SolicitudPrueba("S-1", "P-1", "MED-1", "TAC",
                PrioridadSolicitud.URGENTE, EstadoSolicitud.PENDIENTE);
        repo.guardar(propia);
        repo.guardar(new SolicitudPrueba("S-2", "P-2", "TAC", PrioridadSolicitud.ORDINARIO,
                EstadoSolicitud.PENDIENTE));

        assertEquals(java.util.List.of(propia), repo.buscarPorMedico("med-1"));
    }

    @Test
    @DisplayName("RM-EU-02")
    void transicionPendienteEsCondicionalYConservaElRegistro() {
        SolicitudRepositorioEnMemoria repo = new SolicitudRepositorioEnMemoria();
        repo.guardar(new SolicitudPrueba("S-1", "P-1", "MED-1", "TAC",
                PrioridadSolicitud.URGENTE, EstadoSolicitud.PENDIENTE));

        assertTrue(repo.cancelarPendiente("S-1", "MED-1"));
        assertFalse(repo.cancelarPendiente("S-1", "MED-1"));
        assertEquals(EstadoSolicitud.CANCELADA, repo.buscarPorId("S-1").orElseThrow().estado());
    }
}
