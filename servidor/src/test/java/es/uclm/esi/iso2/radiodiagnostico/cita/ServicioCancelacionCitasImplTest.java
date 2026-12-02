package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudPrueba;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudRepositorioEnMemoria;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ServicioCancelacionCitasImplTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2027, 1, 10, 12, 0);
    private static final LocalDateTime FECHA_CITA = LocalDateTime.of(2027, 1, 20, 9, 30);

    private CitaRepositorioEnMemoria citas;
    private SolicitudRepositorioEnMemoria solicitudes;
    private CancelacionRepositorioEnMemoria cancelaciones;
    private ServicioCancelacionCitas servicio;

    @BeforeEach
    void preparar() {
        citas = new CitaRepositorioEnMemoria();
        solicitudes = new SolicitudRepositorioEnMemoria();
        cancelaciones = new CancelacionRepositorioEnMemoria();
        solicitudes.guardar(new SolicitudPrueba("SOL-001", "FICTICIO-001", "Radiografía",
                PrioridadSolicitud.ORDINARIO, EstadoSolicitud.CITADA));
        citas.guardar(new Cita("CITA-SOL-001", "SOL-001", "FICTICIO-001", "Radiografía",
                FECHA_CITA, "SALA-RX-1", EstadoCita.ASIGNADA));
        Clock reloj = Clock.fixed(AHORA.toInstant(ZoneOffset.UTC), ZoneId.of("UTC"));
        servicio = new ServicioCancelacionCitasImpl(citas, solicitudes, cancelaciones, reloj);
    }

    @Test
    void cancelaLaCitaYSuSolicitudYGuardaElMotivo() {
        Cancelacion cancelacion = servicio.cancelarCita(" CITA-SOL-001 ", " El paciente no puede acudir ");

        assertEquals(EstadoCita.CANCELADA, citas.buscarPorId("CITA-SOL-001").orElseThrow().estado());
        assertEquals(EstadoSolicitud.CANCELADA, solicitudes.buscarPorId("SOL-001").orElseThrow().estado());
        assertEquals("El paciente no puede acudir", cancelacion.motivo());
        assertEquals(AHORA, cancelacion.fechaCancelacion());
        assertEquals(1, cancelaciones.buscarTodas().size());
    }

    @Test
    void laCitaCanceladaDejaLibreLaSala() {
        assertTrue(citas.existeCitaEn("SALA-RX-1", FECHA_CITA));

        servicio.cancelarCita("CITA-SOL-001", "Avería del equipo");

        assertFalse(citas.existeCitaEn("SALA-RX-1", FECHA_CITA));
    }

    @Test
    void sePuedeCancelarUnaCitaConfirmada() {
        citas.actualizar(new Cita("CITA-SOL-001", "SOL-001", "FICTICIO-001", "Radiografía",
                FECHA_CITA, "SALA-RX-1", EstadoCita.CONFIRMADA));

        servicio.cancelarCita("CITA-SOL-001", "Avería del equipo");

        assertEquals(EstadoCita.CANCELADA, citas.buscarPorId("CITA-SOL-001").orElseThrow().estado());
    }

    @Test
    void noSePuedeCancelarDosVeces() {
        servicio.cancelarCita("CITA-SOL-001", "Avería del equipo");

        assertThrows(CitaNoCancelableException.class,
                () -> servicio.cancelarCita("CITA-SOL-001", "Otra vez"));
        assertEquals(1, cancelaciones.buscarTodas().size());
    }

    @Test
    void noSePuedeCancelarUnaCitaPasada() {
        citas.actualizar(new Cita("CITA-SOL-001", "SOL-001", "FICTICIO-001", "Radiografía",
                AHORA.minusMinutes(1), "SALA-RX-1", EstadoCita.ASIGNADA));

        assertThrows(CitaNoCancelableException.class,
                () -> servicio.cancelarCita("CITA-SOL-001", "Avería del equipo"));
    }

    @Test
    void citaInexistente() {
        assertThrows(CitaNoEncontradaException.class,
                () -> servicio.cancelarCita("CITA-SOL-999", "Avería del equipo"));
    }

    @Test
    void sinMotivoSeRechaza() {
        assertThrows(DatosCancelacionInvalidosException.class,
                () -> servicio.cancelarCita("CITA-SOL-001", "   "));
        assertEquals(EstadoCita.ASIGNADA, citas.buscarPorId("CITA-SOL-001").orElseThrow().estado());
    }

    @Test
    void motivoDemasiadoLargoSeRechaza() {
        String motivo = "x".repeat(ServicioCancelacionCitas.LONGITUD_MAXIMA_MOTIVO + 1);

        assertThrows(DatosCancelacionInvalidosException.class,
                () -> servicio.cancelarCita("CITA-SOL-001", motivo));
    }
}
