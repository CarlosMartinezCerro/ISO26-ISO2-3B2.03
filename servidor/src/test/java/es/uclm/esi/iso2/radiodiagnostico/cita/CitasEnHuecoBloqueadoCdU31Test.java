package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorCitas;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudPrueba;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudRepositorioEnMemoria;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * PX-3 del CdU28, cerrado en el CdU31 (D-027): el CdU25 (asignar) y el CdU26 (reprogramar) no dejan una
 * cita en un hueco bloqueado. Unidades PA y PR de {@code docs/testing/CdU31-diseno-pruebas.md}.
 * Hueco bloqueado: 16/03/2027 de 10:00 a 10:30 en SALA-1.
 */
@DisplayName("CdU31 · Citas en huecos bloqueados (PX-3 del CdU28)")
class CitasEnHuecoBloqueadoCdU31Test {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDate HOY = LocalDate.of(2027, 3, 15);
    private static final LocalDate DIA = HOY.plusDays(1);
    private static final Clock RELOJ = Clock.fixed(HOY.atTime(10, 0).atZone(ZONA).toInstant(), ZONA);

    private static BloqueoHuecoRepositorioEnMemoria bloqueos() {
        BloqueoHuecoRepositorioEnMemoria bloqueos = new BloqueoHuecoRepositorioEnMemoria();
        bloqueos.guardar(new BloqueoHueco("00000001R", DIA, LocalTime.of(10, 0), "SALA-1", "Mantenimiento"));
        return bloqueos;
    }

    @Nested
    @DisplayName("PA · Asignar cita (CdU25)")
    class Asignar {

        private final SolicitudRepositorioEnMemoria solicitudes = new SolicitudRepositorioEnMemoria();
        private final CitaRepositorioEnMemoria citas = new CitaRepositorioEnMemoria();
        private final ServicioCitasImpl servicio = new ServicioCitasImpl(solicitudes, citas, RELOJ, bloqueos());

        Asignar() {
            solicitudes.guardar(new SolicitudPrueba("SOL-1", "FICTICIO-001", "00000001R", "Radiografía",
                    PrioridadSolicitud.URGENTE, EstadoSolicitud.PENDIENTE));
        }

        @ParameterizedTest(name = "{0} · {1} en {2} → {3}")
        @CsvSource({
                "PA-EU-01, 10:00, SALA-1, BLOQUEADO",     // justo en el hueco bloqueado
                "PA-EU-02, 09:45, SALA-1, BLOQUEADO",     // se solapa con el principio del hueco
                "PA-EU-03, 10:30, SALA-1, ASIGNADA",      // empieza al acabar el hueco
                "PA-EU-04, 10:00, SALA-2, ASIGNADA",      // otra sala
        })
        @DisplayName("PA · asignar dentro y fuera del hueco bloqueado")
        void asignar(String id, String hora, String sala, String esperado) {
            DatosAsignacionCita datos = new DatosAsignacionCita("SOL-1", DIA.atTime(LocalTime.parse(hora)), sala);
            if ("BLOQUEADO".equals(esperado)) {
                assertThrows(HuecoBloqueadoException.class, () -> servicio.asignarCita(datos), id);
                assertTrue(citas.buscarPorSolicitud("SOL-1").isEmpty(), id + ": no se guarda la cita");
                assertEquals(EstadoSolicitud.PENDIENTE, solicitudes.buscarPorId("SOL-1").orElseThrow().estado());
            } else {
                assertEquals(EstadoCita.ASIGNADA, servicio.asignarCita(datos).estado(), id);
            }
        }

        @Test
        @DisplayName("PA-EU-05 · el controlador del CdU25 responde con el mensaje del hueco bloqueado")
        void controlador() {
            ResultadoAsignacion resultado = new ControladorCitas(servicio).asignarCita(
                    new DatosAsignacionCita("SOL-1", DIA.atTime(10, 0), "SALA-1"));

            assertFalse(resultado.correcto());
            assertTrue(resultado.mensaje().contains("hueco bloqueado"), resultado.mensaje());
        }

        @Test
        @DisplayName("PA-EU-06 · regresión: el constructor anterior no tiene bloqueos y asigna como antes")
        void constructorAnterior() {
            ServicioCitasImpl anterior = new ServicioCitasImpl(solicitudes, citas, RELOJ);

            assertEquals(EstadoCita.ASIGNADA, anterior.asignarCita(
                    new DatosAsignacionCita("SOL-1", DIA.atTime(10, 0), "SALA-1")).estado());
        }
    }

    @Nested
    @DisplayName("PR · Reprogramar cita (CdU26)")
    class Reprogramar {

        private final CitaRepositorioEnMemoria citas = new CitaRepositorioEnMemoria();
        private final ServicioReprogramacionCitasImpl servicio =
                new ServicioReprogramacionCitasImpl(citas, RELOJ, null, bloqueos());

        Reprogramar() {
            citas.guardar(new Cita("CITA-1", "SOL-1", "FICTICIO-001", "Radiografía", DIA.atTime(12, 0), "SALA-1",
                    EstadoCita.ASIGNADA));
        }

        @ParameterizedTest(name = "{0} · a las {1} → {2}")
        @CsvSource({
                "PR-EU-01, 10:00, BLOQUEADO",
                "PR-EU-02, 10:15, BLOQUEADO",
                "PR-EU-03, 09:30, REPROGRAMADA",   // acaba justo al empezar el hueco
                "PR-EU-04, 10:30, REPROGRAMADA",
        })
        @DisplayName("PR · reprogramar dentro y fuera del hueco bloqueado")
        void reprogramar(String id, String hora, String esperado) {
            LocalDateTime nueva = DIA.atTime(LocalTime.parse(hora));
            if ("BLOQUEADO".equals(esperado)) {
                assertThrows(HuecoBloqueadoException.class, () -> servicio.reprogramar("CITA-1", nueva, "Motivo"), id);
                assertEquals(DIA.atTime(12, 0), citas.buscarPorId("CITA-1").orElseThrow().fechaHora(), id);
            } else {
                assertEquals(nueva, servicio.reprogramar("CITA-1", nueva, "Motivo").fechaHora(), id);
            }
        }

        @Test
        @DisplayName("PR-EU-05 · el hueco bloqueado se trata como ocupado (HuecoBloqueadoException es HuecoOcupadoException)")
        void herencia() {
            assertThrows(HuecoOcupadoException.class,
                    () -> servicio.reprogramar("CITA-1", DIA.atTime(10, 0), "Motivo"));
        }

        @Test
        @DisplayName("PR-EU-06 · regresión: los constructores anteriores no tienen bloqueos")
        void constructoresAnteriores() {
            assertEquals(DIA.atTime(10, 0), new ServicioReprogramacionCitasImpl(citas, RELOJ)
                    .reprogramar("CITA-1", DIA.atTime(10, 0), "Motivo").fechaHora());
        }
    }
}
