package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

class SolicitudRepositorioEnMemoriaCdU12Test {
    @Nested class EachUse {
        @Test @DisplayName("MG-EU-01")
        void guardaYPermiteRecuperarSolicitudPorIdYPaciente() {
            SolicitudRepositorioEnMemoria repo = new SolicitudRepositorioEnMemoria();
            SolicitudPrueba s = new SolicitudPrueba("SOL-1", "12345678A", "TAC", PrioridadSolicitud.URGENTE, EstadoSolicitud.PENDIENTE);
            repo.guardar(s);
            assertEquals(s, repo.buscarPorId("SOL-1").orElseThrow());
            assertTrue(repo.buscarPorPaciente("12345678A").contains(s));
        }
    }
}
