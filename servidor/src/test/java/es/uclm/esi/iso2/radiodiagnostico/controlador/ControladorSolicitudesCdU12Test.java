package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.*;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

class ControladorSolicitudesCdU12Test {
    private final ServicioSolicitudes servicio = mock(ServicioSolicitudes.class);

    @Nested class EachUse {
        @Test @DisplayName("CP-EU-01")
        void confirmaSolicitudDelServicio() {
            when(servicio.solicitar(anyString(), any())).thenReturn(new SolicitudPrueba(
                    "SOL-1", "12345678A", "00000001R", "TAC", PrioridadSolicitud.URGENTE, EstadoSolicitud.PENDIENTE));
            ResultadoSolicitud r = new ControladorSolicitudes(servicio).solicitar(
                    "12345678A", new DatosSolicitudPrueba("00000001R", "TAC", PrioridadSolicitud.URGENTE));
            assertTrue(r.correcto());
            assertEquals("SOL-1", r.idSolicitud());
            assertEquals("PENDIENTE", r.estado().name());
            verify(servicio).solicitar("12345678A", new DatosSolicitudPrueba("00000001R", "TAC", PrioridadSolicitud.URGENTE));
        }

        @Test @DisplayName("CP-EU-02")
        void convierteDatosInvalidosEnResultadoFallido() {
            when(servicio.solicitar(anyString(), any())).thenThrow(new DatosSolicitudInvalidosException("tipo inválido"));
            ResultadoSolicitud r = new ControladorSolicitudes(servicio).solicitar("12345678A", null);
            assertFalse(r.correcto());
            assertEquals("tipo inválido", r.mensaje());
            assertNull(r.idSolicitud());
            assertNull(r.estado());
        }

        @Test @DisplayName("CL-EU-01")
        void delegaCatalogo() {
            when(servicio.listarPruebasDisponibles()).thenReturn(List.of("TAC"));
            assertEquals(List.of("TAC"), new ControladorSolicitudes(servicio).pruebasDisponibles());
        }
    }

    @Nested class ErrorGuessing {
        @Test @DisplayName("CP-PF-01")
        void noConvierteFalloDePersistenciaEnExito() {
            when(servicio.solicitar(anyString(), any())).thenThrow(new IllegalStateException("BD"));
            assertThrows(IllegalStateException.class,
                    () -> new ControladorSolicitudes(servicio).solicitar("12345678A", null));
        }
    }
}
