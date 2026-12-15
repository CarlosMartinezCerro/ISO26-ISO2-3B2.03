package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** CdU30, unidad SR: lo que cambia el CdU30 en {@link SolicitudPrueba}. Diseño: CdU30-diseno-pruebas.md. */
@DisplayName("CdU30 · SolicitudPrueba")
class SolicitudPruebaCdU30Test {

    private static final LocalDateTime CREADA = LocalDateTime.of(2026, 12, 1, 9, 0);

    @Nested
    @DisplayName("SR · Each use")
    class EachUse {

        @Test
        @DisplayName("SR-EU-01: constructor de 5 parámetros")
        void constructorDeCinco() {
            SolicitudPrueba solicitud = new SolicitudPrueba("SOL-001", "FICTICIO-001", "Radiografía",
                    PrioridadSolicitud.URGENTE, EstadoSolicitud.PENDIENTE);

            assertEquals(new SolicitudPrueba("SOL-001", "FICTICIO-001", null, "Radiografía",
                    PrioridadSolicitud.URGENTE, EstadoSolicitud.PENDIENTE, null), solicitud);
        }

        @Test
        @DisplayName("SR-EU-02: constructor de 6 parámetros")
        void constructorDeSeis() {
            SolicitudPrueba solicitud = new SolicitudPrueba("SOL-001", "FICTICIO-001", "00000001R", "Radiografía",
                    PrioridadSolicitud.URGENTE, EstadoSolicitud.PENDIENTE);

            assertEquals(null, solicitud.fechaSolicitud());
            assertEquals("00000001R", solicitud.dniMedico());
        }

        @Test
        @DisplayName("SR-EU-03: conPrioridad conserva el médico y la fecha")
        void conPrioridadConservaMedicoYFecha() {
            assertEquals(new SolicitudPrueba("SOL-001", "FICTICIO-001", "00000001R", "Radiografía",
                            PrioridadSolicitud.URGENTE, EstadoSolicitud.PENDIENTE, CREADA),
                    completa(CREADA).conPrioridad(PrioridadSolicitud.URGENTE));
        }

        @Test
        @DisplayName("SR-EU-04: conEstado conserva la fecha")
        void conEstadoConservaLaFecha() {
            assertEquals(new SolicitudPrueba("SOL-001", "FICTICIO-001", "00000001R", "Radiografía",
                            PrioridadSolicitud.ORDINARIO, EstadoSolicitud.CITADA, CREADA),
                    completa(CREADA).conEstado(EstadoSolicitud.CITADA));
        }

        @Test
        @DisplayName("SR-EU-05: conPrioridad sin fecha")
        void conPrioridadSinFecha() {
            assertEquals(new SolicitudPrueba("SOL-001", "FICTICIO-001", "00000001R", "Radiografía",
                            PrioridadSolicitud.URGENTE, EstadoSolicitud.PENDIENTE, null),
                    completa(null).conPrioridad(PrioridadSolicitud.URGENTE));
        }
    }

    private static SolicitudPrueba completa(LocalDateTime fecha) {
        return new SolicitudPrueba("SOL-001", "FICTICIO-001", "00000001R", "Radiografía",
                PrioridadSolicitud.ORDINARIO, EstadoSolicitud.PENDIENTE, fecha);
    }
}
