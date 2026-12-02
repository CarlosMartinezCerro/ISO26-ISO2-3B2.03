package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosReprogramacionCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoReprogramacion;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioReprogramacionCitasImpl;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ControladorReprogramacionCitasTest {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 16, 10, 0);
    private static final LocalDateTime NUEVA_FECHA = LocalDateTime.of(2026, 11, 20, 12, 0);
    private static final String ID = "CITA-SOL-001";

    private CitaRepositorioEnMemoria citas;
    private ControladorReprogramacionCitas controlador;

    @BeforeEach
    void crearControlador() {
        citas = new CitaRepositorioEnMemoria();
        controlador = controlador(citas);
    }

    @Test
    void reprogramacionCorrectaMuestraLaNuevaFecha() {
        ResultadoReprogramacion resultado = reprogramar(ID, NUEVA_FECHA, "Avería");

        assertTrue(resultado.correcto());
        assertTrue(resultado.mensaje().contains("20/11/2026 12:00"), resultado.mensaje());
    }

    @Test
    void cadaCausaDeRechazoTieneSuMensaje() {
        citas.guardar(new Cita("CITA-SOL-002", "SOL-002", "FICTICIO-002", "TAC",
                NUEVA_FECHA, "SALA-RX-1", EstadoCita.ASIGNADA));

        assertRechazo("El campo motivo es obligatorio.", reprogramar(ID, NUEVA_FECHA, ""));
        assertRechazo("No existe la cita CITA-X.", reprogramar("CITA-X", NUEVA_FECHA, "Avería"));
        assertRechazo("La nueva fecha debe ser una fecha futura.", reprogramar(ID, AHORA, "Avería"));
        assertRechazo("La cita debe empezar y terminar dentro del horario del servicio (08:00-20:00).",
                reprogramar(ID, NUEVA_FECHA.withHour(21), "Avería"));
        assertRechazo("La sala SALA-RX-1 ya está ocupada el 20/11/2026 12:00.",
                reprogramar(ID, NUEVA_FECHA, "Avería"));
    }

    @Test
    void falloDeLaBaseDeDatosDevuelveUnMensajeSinDetallesInternos() {
        controlador = controlador(new CitaRepositorioEnMemoria() {
            @Override
            public void actualizar(Cita cita) {
                throw new IllegalStateException("detalle interno");
            }
        });

        assertRechazo(ControladorReprogramacionCitas.ERROR_GUARDAR_CITA,
                reprogramar(ID, NUEVA_FECHA, "Avería"));
    }

    @Test
    void devuelveLasCitasEncontradas() {
        assertEquals(1, controlador.buscarCitas(ID).size());
    }

    private static void assertRechazo(String mensaje, ResultadoReprogramacion resultado) {
        assertFalse(resultado.correcto());
        assertEquals(mensaje, resultado.mensaje());
    }

    private ResultadoReprogramacion reprogramar(String idCita, LocalDateTime fecha, String motivo) {
        return controlador.reprogramarCita(idCita, new DatosReprogramacionCita(fecha, motivo));
    }

    private static ControladorReprogramacionCitas controlador(CitaRepositorioEnMemoria repositorio) {
        repositorio.guardar(new Cita(ID, "SOL-001", "FICTICIO-001", "Radiografía",
                LocalDateTime.of(2026, 11, 18, 9, 30), "SALA-RX-1", EstadoCita.ASIGNADA));
        return new ControladorReprogramacionCitas(new ServicioReprogramacionCitasImpl(repositorio,
                Clock.fixed(AHORA.atZone(ZONA).toInstant(), ZONA)));
    }
}
