package es.uclm.esi.iso2.radiodiagnostico.prueba;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

class ServicioConsultaSeguimientoCdU15Test {
    @Test
    @DisplayName("SC-EU-01")
    void lasRepeticionesCanceladasSeConservanEnElHistoricoPeroNoQuedanComoProximas() {
        LocalDate hoy = LocalDate.of(2026, 12, 3);
        RepeticionSeguimiento cancelada = new RepeticionSeguimiento("SEG-1-1", "SEG-1", 1,
                hoy.plusDays(1), EstadoRepeticionSeguimiento.CANCELADA);
        SolicitudSeguimiento solicitud = new SolicitudSeguimiento("SEG-1", "P-1", "M-1", "TAC",
                "indicación", "justificación", PrioridadSolicitud.URGENTE,
                new PeriodicidadSeguimiento(1, UnidadPeriodicidad.MESES), hoy, 1, null,
                List.of(cancelada));
        ServicioSolicitudSeguimiento fuente = new ServicioSolicitudSeguimiento() {
            public SolicitudSeguimiento solicitar(DatosSolicitudSeguimiento datos) { throw new UnsupportedOperationException(); }
            public Optional<SolicitudSeguimiento> buscarPorId(String id) { return Optional.of(solicitud); }
            public List<SolicitudSeguimiento> buscarPorPaciente(String dni) { return List.of(solicitud); }
            public List<SolicitudSeguimiento> listarSolicitudesPendientes() { return List.of(); }
            public SolicitudSeguimiento setPrioridad(String idSolicitud, PrioridadSolicitud nuevaPrioridad) { throw new UnsupportedOperationException(); }
            public int getNumSolicitudes() { throw new UnsupportedOperationException(); }
            public java.util.Map<PrioridadSolicitud, Integer> getPrioridadSolicitudes() {
                throw new UnsupportedOperationException();
            }
        };

        SeguimientoPeriodico resultado = new ServicioConsultaSeguimientoImpl(fuente,
                Clock.fixed(Instant.parse("2026-12-03T00:00:00Z"), ZoneOffset.UTC))
                .consultarSeguimientos("P-1").getFirst();

        assertNull(resultado.proximaFecha());
        assertEquals(SeguimientoPeriodico.FINALIZADO, resultado.estado());
        assertEquals(EstadoRepeticionSeguimiento.CANCELADA, resultado.repeticiones().getFirst().estado());
    }
}
