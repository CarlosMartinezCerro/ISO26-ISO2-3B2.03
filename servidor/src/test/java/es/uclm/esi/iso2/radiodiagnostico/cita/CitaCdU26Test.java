package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * CdU26, unidad CI (lo que añade el CdU26 a {@link Cita}). Diseño: docs/testing/CdU26-diseno-pruebas.md.
 * CI-EU-04 (las constantes) ya lo cubre {@link ServicioReprogramacionCitasImplTest}.
 */
@DisplayName("CdU26 · Cita")
class CitaCdU26Test {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 11, 18, 9, 30);
    private static final LocalDateTime NUEVA = LocalDateTime.of(2026, 11, 20, 12, 0);

    @Nested
    @DisplayName("CI · Each use")
    class EachUse {

        @Test
        @DisplayName("CI-EU-01: el constructor de 7 parámetros deja la cita sin historial")
        void constructorDeSieteParametros() {
            Cita cita = new Cita("CITA-SOL-001", "SOL-001", "FICTICIO-001", "Radiografía", FECHA,
                    "SALA-RX-1", EstadoCita.ASIGNADA);

            assertEquals(new Cita("CITA-SOL-001", "SOL-001", "FICTICIO-001", "Radiografía", FECHA,
                    "SALA-RX-1", EstadoCita.ASIGNADA, null, 0), cita);
        }

        @Test
        @DisplayName("CI-EU-02: reprogramar una cita asignada sin historial")
        void reprogramarSinHistorial() {
            Cita cita = new Cita("CITA-SOL-001", "SOL-001", "FICTICIO-001", "Radiografía", FECHA,
                    "SALA-RX-1", EstadoCita.ASIGNADA);

            assertEquals(new Cita("CITA-SOL-001", "SOL-001", "FICTICIO-001", "Radiografía", NUEVA,
                    "SALA-RX-1", EstadoCita.ASIGNADA, "Avería", 1), cita.reprogramar(NUEVA, "Avería"));
        }

        @Test
        @DisplayName("CI-EU-03: reprogramar una cita confirmada con historial")
        void reprogramarConHistorial() {
            Cita cita = new Cita("CITA-SOL-001", "SOL-001", "FICTICIO-001", "Radiografía", FECHA,
                    "SALA-RX-1", EstadoCita.CONFIRMADA, "Cambio anterior", 2);

            assertEquals(new Cita("CITA-SOL-001", "SOL-001", "FICTICIO-001", "Radiografía", NUEVA,
                    "SALA-RX-1", EstadoCita.ASIGNADA, "Avería", 3), cita.reprogramar(NUEVA, "Avería"));
        }
    }
}
