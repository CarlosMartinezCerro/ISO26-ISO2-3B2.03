package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Lo que el CdU26 añade a CitaRepositorioEnMemoria: historial de reprogramaciones y solapes. */
class CitaRepositorioEnMemoriaCdU26Test {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 1, 10, 0);

    private CitaRepositorioEnMemoria repositorio;

    @BeforeEach
    void crearRepositorio() {
        repositorio = new CitaRepositorioEnMemoria();
        repositorio.guardar(new Cita("CITA-1", "SOL-1", "FICTICIO-001", "Radiografía",
                FECHA, "SALA-RX-1", EstadoCita.ASIGNADA));
    }

    @Test
    void laMismaHoraYLosSolapesParcialesSeDetectan() {
        assertTrue(solapa("SALA-RX-1", FECHA, "CITA-2"));
        assertTrue(solapa("SALA-RX-1", FECHA.plusMinutes(15), "CITA-2"));
        assertTrue(solapa("SALA-RX-1", FECHA.minusMinutes(15), "CITA-2"));
    }

    @Test
    void lasCitasConsecutivasNoSeSolapan() {
        assertFalse(solapa("SALA-RX-1", FECHA.plusMinutes(30), "CITA-2"));
        assertFalse(solapa("SALA-RX-1", FECHA.minusMinutes(30), "CITA-2"));
    }

    @Test
    void niOtraSalaNiLaPropiaCitaCuentan() {
        assertFalse(solapa("SALA-RX-2", FECHA, "CITA-2"));
        assertFalse(solapa("SALA-RX-1", FECHA, "CITA-1"));
    }

    @Test
    void actualizarSinHistorialNoBorraElQueHabia() {
        Cita reprogramada = repositorio.buscarPorId("CITA-1").orElseThrow()
                .reprogramar(FECHA.plusDays(1), "Avería del equipo");
        repositorio.actualizar(reprogramada);

        repositorio.actualizar(new Cita("CITA-1", "SOL-1", "FICTICIO-001", "Radiografía",
                FECHA.plusDays(1), "SALA-RX-1", EstadoCita.CONFIRMADA));

        assertEquals(new Cita("CITA-1", "SOL-1", "FICTICIO-001", "Radiografía", FECHA.plusDays(1),
                "SALA-RX-1", EstadoCita.CONFIRMADA, "Avería del equipo", 1),
                repositorio.buscarPorId("CITA-1").orElseThrow());
    }

    private boolean solapa(String sala, LocalDateTime inicio, String idExcluida) {
        return repositorio.existeSolapamiento(sala, inicio, Cita.DURACION, idExcluida);
    }
}
