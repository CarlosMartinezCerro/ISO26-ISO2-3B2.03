package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import es.uclm.esi.iso2.radiodiagnostico.prueba.ServicioSolicitudSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.SolicitudSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.PeriodicidadSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.UnidadPeriodicidad;
import es.uclm.esi.iso2.radiodiagnostico.prueba.RepeticionSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.EstadoRepeticionSeguimiento;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("CdU29 · ServicioListaEsperaImpl")
class ServicioListaEsperaImplCdU29Test {

    @Nested
    @DisplayName("SL · Each use")
    class EachUse {
        @Test
        @DisplayName("SL-EU-01 · constructores nulos")
        void constructoresNulos() {
            assertThrows(NullPointerException.class,
                    () -> new ServicioListaEsperaImpl(null, mock(ServicioSolicitudSeguimiento.class)));
            assertThrows(NullPointerException.class,
                    () -> new ServicioListaEsperaImpl(mock(ServicioSolicitudes.class), null));
        }

        @Test
        @DisplayName("SL-EU-02 · une diagnósticas y seguimientos por el orden definido")
        void cargaOrdenada() {
            ServicioSolicitudes diagnosticas = mock(ServicioSolicitudes.class);
            ServicioSolicitudSeguimiento seguimientos = mock(ServicioSolicitudSeguimiento.class);
            when(diagnosticas.listarSolicitudesPendientes()).thenReturn(List.of(
                    solicitudDiagnostica("SOL-2", PrioridadSolicitud.ORDINARIO)));
            when(seguimientos.listarSolicitudesPendientes()).thenReturn(List.of(
                    solicitudSeguimiento("SEG-1", PrioridadSolicitud.URGENTE)));

            List<ResumenSolicitud> resultado =
                    new ServicioListaEsperaImpl(diagnosticas, seguimientos).cargarSolicitudPendientes();

            assertEquals("SEG-1", resultado.get(0).idSolicitud());
            assertEquals("SOL-2", resultado.get(1).idSolicitud());
        }
    }

    @Nested
    @DisplayName("SL · Pairwise")
    class Pairwise {
        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu29/sl-pairwise.csv", numLinesToSkip = 1)
        @DisplayName("SL · pairwise")
        void pairwise(String id, String tipo, String idSolicitud, String prioridad,
                      String resultado) {
            ServicioSolicitudes diagnosticas = mock(ServicioSolicitudes.class);
            ServicioSolicitudSeguimiento seguimientos = mock(ServicioSolicitudSeguimiento.class);
            ServicioListaEsperaImpl servicio =
                    new ServicioListaEsperaImpl(diagnosticas, seguimientos);
            TipoSolicitud tipoValor = tipo.equals("-") ? null : TipoSolicitud.valueOf(tipo);
            String idValor = idSolicitud == null || idSolicitud.equals("-") ? null : idSolicitud;
            PrioridadSolicitud prioridadValor =
                    prioridad == null || prioridad.equals("-") ? null : PrioridadSolicitud.valueOf(prioridad);

            if (resultado.equals("OK")) {
                servicio.setPrioridad(tipoValor, idValor, prioridadValor);
                if (tipoValor == TipoSolicitud.DIAGNOSTICA) {
                    verify(diagnosticas).setPrioridad(idValor.trim(), prioridadValor);
                } else {
                    verify(seguimientos).setPrioridad(idValor.trim(), prioridadValor);
                }
            } else {
                assertThrows(DatosPrioridadInvalidosException.class,
                        () -> servicio.setPrioridad(tipoValor, idValor, prioridadValor), id);
            }
        }
    }

    @Nested
    @DisplayName("SL · Conjetura de errores")
    class ConjeturaErrores {
        @ParameterizedTest
        @CsvSource({
                "SL-CJ-01, , DIAGNOSTICA, URGENTE",
                "SL-CJ-02,    , DIAGNOSTICA, URGENTE",
                "SL-CJ-03, SOL-001, , URGENTE",
                "SL-CJ-04, SOL-001, DIAGNOSTICA,"
        })
        void errores(String id, String idSolicitud, String tipo, String prioridad) {
            ServicioListaEsperaImpl servicio = new ServicioListaEsperaImpl(
                    mock(ServicioSolicitudes.class), mock(ServicioSolicitudSeguimiento.class));
            TipoSolicitud tipoValor = tipo == null || tipo.isBlank() ? null : TipoSolicitud.valueOf(tipo);
            String idValor = idSolicitud == null || idSolicitud.isBlank() ? null : idSolicitud;
            PrioridadSolicitud prioridadValor =
                    prioridad == null || prioridad.isBlank() ? null : PrioridadSolicitud.valueOf(prioridad);
            assertThrows(DatosPrioridadInvalidosException.class,
                    () -> servicio.setPrioridad(tipoValor, idValor, prioridadValor), id);
        }
    }

    private static SolicitudPrueba solicitudDiagnostica(String id, PrioridadSolicitud prioridad) {
        return new SolicitudPrueba(id, "12345678Z", "TAC", prioridad, EstadoSolicitud.PENDIENTE);
    }

    private static SolicitudSeguimiento solicitudSeguimiento(String id, PrioridadSolicitud prioridad) {
        RepeticionSeguimiento repeticion = new RepeticionSeguimiento(
                "REP-1", id, 1, LocalDate.of(2026, 12, 10),
                EstadoRepeticionSeguimiento.PENDIENTE_CITA);
        return new SolicitudSeguimiento(id, "12345678Z", "87654321A", "TAC", "indicación",
                "justificación", prioridad,
                new PeriodicidadSeguimiento(1, UnidadPeriodicidad.MESES),
                LocalDate.of(2026, 12, 10), 1, null, List.of(repeticion));
    }
}
