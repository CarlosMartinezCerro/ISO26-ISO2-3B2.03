package es.uclm.esi.iso2.radiodiagnostico.prueba;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import es.uclm.esi.iso2.radiodiagnostico.prueba.DatosSeguimientoInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudNoEncontradaException;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("CdU29 · ServicioSolicitudSeguimientoImpl")
class ServicioSolicitudSeguimientoCdU29Test {

    @Nested
    @DisplayName("SS · Pairwise y conjeturas")
    class Operaciones {
        @ParameterizedTest
        @CsvSource({
                "SS-PW-01, SEG-001, URGENTE, PREFERENTE, CAMBIA",
                "SS-PW-02, SEG-001, URGENTE, URGENTE, IGUAL",
                "SS-PW-03, DESCONOCIDO, URGENTE, PREFERENTE, NO_ENCONTRADA",
                "SS-PW-04, , URGENTE, PREFERENTE, DATOS"
        })
        void setPrioridad(String id, String idSolicitud, String actual, String nueva, String resultado) {
            SolicitudSeguimientoRepositorioEnMemoria repositorio =
                    new SolicitudSeguimientoRepositorioEnMemoria();
            if (idSolicitud != null && !idSolicitud.equals("DESCONOCIDO")) {
                repositorio.guardar(seguimiento(idSolicitud, PrioridadSolicitud.valueOf(actual),
                        EstadoRepeticionSeguimiento.PENDIENTE_CITA));
            }
            ServicioSolicitudSeguimientoImpl servicio =
                    new ServicioSolicitudSeguimientoImpl(repositorio, mock(CatalogoTiposPrueba.class),
                            mock(RegistroMedicos.class), java.time.Clock.systemUTC());

            if (resultado.equals("CAMBIA") || resultado.equals("IGUAL")) {
                SolicitudSeguimiento salida = servicio.setPrioridad(
                        idSolicitud, PrioridadSolicitud.valueOf(nueva));
                assertEquals(PrioridadSolicitud.valueOf(nueva), salida.prioridad());
                assertEquals(PrioridadSolicitud.valueOf(nueva),
                        repositorio.buscarPorId(idSolicitud).orElseThrow().prioridad());
            } else if (resultado.equals("NO_ENCONTRADA")) {
                assertThrows(SolicitudNoEncontradaException.class,
                        () -> servicio.setPrioridad(idSolicitud, PrioridadSolicitud.valueOf(nueva)));
            } else {
                assertThrows(DatosSeguimientoInvalidosException.class,
                        () -> servicio.setPrioridad("", PrioridadSolicitud.valueOf(nueva)));
            }
        }

        @Test
        void listaSoloSeguimientosPendientes() {
            SolicitudSeguimientoRepositorioEnMemoria repositorio =
                    new SolicitudSeguimientoRepositorioEnMemoria();
            repositorio.guardar(seguimiento("SEG-1", PrioridadSolicitud.URGENTE,
                    EstadoRepeticionSeguimiento.PENDIENTE_CITA));
            repositorio.guardar(seguimiento("SEG-2", PrioridadSolicitud.PREFERENTE,
                    EstadoRepeticionSeguimiento.CITADA));
            ServicioSolicitudSeguimientoImpl servicio =
                    new ServicioSolicitudSeguimientoImpl(repositorio, mock(CatalogoTiposPrueba.class),
                            mock(RegistroMedicos.class), java.time.Clock.systemUTC());

            List<SolicitudSeguimiento> pendientes = servicio.listarSolicitudesPendientes();

            assertEquals(1, pendientes.size());
            assertEquals("SEG-1", pendientes.get(0).id());
        }
    }

    private static SolicitudSeguimiento seguimiento(String id, PrioridadSolicitud prioridad,
                                                     EstadoRepeticionSeguimiento estado) {
        RepeticionSeguimiento repeticion = new RepeticionSeguimiento(
                "REP-" + id, id, 1, LocalDate.of(2026, 12, 10), estado);
        return new SolicitudSeguimiento(id, "12345678Z", "87654321A", "TAC", "indicación",
                "justificación", prioridad,
                new PeriodicidadSeguimiento(1, UnidadPeriodicidad.MESES),
                LocalDate.of(2026, 12, 10), 1, null, List.of(repeticion));
    }
}
