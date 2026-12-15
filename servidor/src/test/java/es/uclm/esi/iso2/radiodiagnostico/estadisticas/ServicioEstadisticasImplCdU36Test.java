package es.uclm.esi.iso2.radiodiagnostico.estadisticas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioCitas;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.ServicioEncuestas;
import es.uclm.esi.iso2.radiodiagnostico.paciente.ServicioPacientes;
import es.uclm.esi.iso2.radiodiagnostico.prueba.ServicioSolicitudSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ServicioSolicitudes;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU36 · ServicioEstadisticasImpl")
class ServicioEstadisticasImplCdU36Test {

    private ServicioPacientes pacientes;
    private ServicioSolicitudes solicitudesDiagnosticas;
    private ServicioSolicitudSeguimiento solicitudesSeguimiento;
    private ServicioCitas citas;
    private ServicioEncuestas encuestas;

    @BeforeEach
    void prepararDependencias() {
        pacientes = mock(ServicioPacientes.class);
        solicitudesDiagnosticas = mock(ServicioSolicitudes.class);
        solicitudesSeguimiento = mock(ServicioSolicitudSeguimiento.class);
        citas = mock(ServicioCitas.class);
        encuestas = mock(ServicioEncuestas.class);

        when(pacientes.getNumPacientes()).thenReturn(7);
        when(solicitudesDiagnosticas.getNumSolicitudes()).thenReturn(2);
        when(solicitudesDiagnosticas.getPrioridadSolicitudes()).thenReturn(prioridades(2, 1, 0));
        when(solicitudesSeguimiento.getNumSolicitudes()).thenReturn(3);
        when(solicitudesSeguimiento.getPrioridadSolicitudes()).thenReturn(prioridades(3, 0, 1));
        when(citas.getNumCitas()).thenReturn(4);
        when(citas.getEstadosCitas()).thenReturn(estados(1, 1, 1, 1));
        when(encuestas.getPuntuacionesMedicos()).thenReturn(List.of(puntuacionMedico()));
        when(encuestas.getPuntuacionMedia()).thenReturn(puntuacionMedia());
    }

    @Nested
    @DisplayName("Each use")
    class EachUse {

        @Test
        @DisplayName("SC-EU-01: se construye con cinco servicios")
        void constructorConDependencias() {
            assertEquals(7, servicio().getEstadisticas().numPacientes());
        }

        @Test
        @DisplayName("SC-EU-02..06: cada dependencia es obligatoria")
        void constructorConDependenciaNula() {
            assertThrows(NullPointerException.class,
                    () -> new ServicioEstadisticasImpl(null, solicitudesDiagnosticas,
                            solicitudesSeguimiento, citas, encuestas));
            assertThrows(NullPointerException.class,
                    () -> new ServicioEstadisticasImpl(pacientes, null,
                            solicitudesSeguimiento, citas, encuestas));
            assertThrows(NullPointerException.class,
                    () -> new ServicioEstadisticasImpl(pacientes, solicitudesDiagnosticas,
                            null, citas, encuestas));
            assertThrows(NullPointerException.class,
                    () -> new ServicioEstadisticasImpl(pacientes, solicitudesDiagnosticas,
                            solicitudesSeguimiento, null, encuestas));
            assertThrows(NullPointerException.class,
                    () -> new ServicioEstadisticasImpl(pacientes, solicitudesDiagnosticas,
                            solicitudesSeguimiento, citas, null));
        }

        @Test
        @DisplayName("SE-EU-01: consolida estadísticas sin avisos")
        void consolidaResultados() {
            Estadisticas resultado = servicio().getEstadisticas();

            assertEquals(7, resultado.numPacientes());
            assertEquals(2, resultado.numSolicitudesDiagnosticas());
            assertEquals(3, resultado.numSolicitudesSeguimiento());
            assertEquals(prioridades(5, 1, 1), resultado.solicitudesPorPrioridad());
            assertEquals(4, resultado.numCitas());
            assertEquals(1, resultado.citasAsignadas());
            assertEquals(1, resultado.citasConfirmadas());
            assertEquals(1, resultado.citasRealizadas());
            assertEquals(1, resultado.citasCanceladas());
            assertEquals(List.of(puntuacionMedico()), resultado.puntuacionesMedicos());
            assertEquals(puntuacionMedia(), resultado.puntuacionMedia());
            assertEquals(List.of(), resultado.avisos());
        }

        @Test
        @DisplayName("SE-EU-03 y SE-EU-12: claves/valores ausentes aportan cero")
        void mapaIncompletoYValorNulo() {
            Map<PrioridadSolicitud, Integer> diagnosticas = new HashMap<>();
            diagnosticas.put(PrioridadSolicitud.URGENTE, null);
            when(solicitudesDiagnosticas.getPrioridadSolicitudes()).thenReturn(diagnosticas);
            when(solicitudesSeguimiento.getPrioridadSolicitudes())
                    .thenReturn(Map.of(PrioridadSolicitud.PREFERENTE, 4));
            when(citas.getEstadosCitas()).thenReturn(Map.of(EstadoCita.ASIGNADA, 2));

            Estadisticas resultado = servicio().getEstadisticas();

            assertEquals(prioridades(0, 4, 0), resultado.solicitudesPorPrioridad());
            assertEquals(2, resultado.citasAsignadas());
            assertEquals(0, resultado.citasConfirmadas());
            assertEquals(0, resultado.citasRealizadas());
            assertEquals(0, resultado.citasCanceladas());
        }

        @Test
        @DisplayName("SE-EU-04..05 y SE-MC: combina mapas de prioridad nulos")
        void mapasNulosDePrioridad() {
            when(solicitudesDiagnosticas.getPrioridadSolicitudes()).thenReturn(null);
            Estadisticas soloSeguimiento = servicio().getEstadisticas();

            assertEquals(prioridades(3, 0, 1), soloSeguimiento.solicitudesPorPrioridad());
            assertEquals(List.of(ServicioEstadisticasImpl.AVISO_SOLICITUDES_DIAGNOSTICAS),
                    soloSeguimiento.avisos());

            when(solicitudesSeguimiento.getPrioridadSolicitudes()).thenReturn(null);
            Estadisticas ambosNulos = servicio().getEstadisticas();
            assertNull(ambosNulos.solicitudesPorPrioridad());
            assertEquals(List.of(ServicioEstadisticasImpl.AVISO_SOLICITUDES_DIAGNOSTICAS,
                    ServicioEstadisticasImpl.AVISO_SOLICITUDES_SEGUIMIENTO), ambosNulos.avisos());
        }

        @Test
        @DisplayName("SE-EU-11b: prioridades de seguimiento null conserva diagnóstico")
        void prioridadesSeguimientoNulas() {
            when(solicitudesSeguimiento.getPrioridadSolicitudes()).thenReturn(null);

            Estadisticas resultado = servicio().getEstadisticas();

            assertEquals(prioridades(2, 1, 0), resultado.solicitudesPorPrioridad());
            assertEquals(List.of(ServicioEstadisticasImpl.AVISO_SOLICITUDES_SEGUIMIENTO),
                    resultado.avisos());
        }

        @Test
        @DisplayName("SE-EU-09b y SE-EU-14: mapa de estados null conserva el total de citas")
        void estadosDeCitasNulos() {
            when(citas.getEstadosCitas()).thenReturn(null);

            Estadisticas resultado = servicio().getEstadisticas();

            assertEquals(4, resultado.numCitas());
            assertNull(resultado.citasAsignadas());
            assertNull(resultado.citasConfirmadas());
            assertNull(resultado.citasRealizadas());
            assertNull(resultado.citasCanceladas());
            assertEquals(List.of(ServicioEstadisticasImpl.AVISO_CITAS), resultado.avisos());
        }

        @Test
        @DisplayName("SE-EU-09b: fallo al consultar estados conserva total de citas")
        void falloAlConsultarEstados() {
            when(citas.getEstadosCitas()).thenThrow(new IllegalStateException("estados"));

            Estadisticas resultado = servicio().getEstadisticas();

            assertEquals(4, resultado.numCitas());
            assertNull(resultado.citasAsignadas());
            assertNull(resultado.citasConfirmadas());
            assertEquals(List.of(ServicioEstadisticasImpl.AVISO_CITAS), resultado.avisos());
        }

        @Test
        @DisplayName("SE-EU-10c/d: resultado null de encuestas genera aviso y descarta ambos valores")
        void resultadosNulosDeEncuestas() {
            when(encuestas.getPuntuacionesMedicos()).thenReturn(null);

            Estadisticas resultado = servicio().getEstadisticas();

            assertEquals(List.of(), resultado.puntuacionesMedicos());
            assertNull(resultado.puntuacionMedia());
            assertEquals(List.of(ServicioEstadisticasImpl.AVISO_ENCUESTAS), resultado.avisos());
        }

        @Test
        @DisplayName("SE-EU-10b/10d: media null descarta la lista de médicos")
        void puntuacionMediaNula() {
            when(encuestas.getPuntuacionMedia()).thenReturn(null);

            Estadisticas resultado = servicio().getEstadisticas();

            assertEquals(List.of(), resultado.puntuacionesMedicos());
            assertNull(resultado.puntuacionMedia());
            assertEquals(List.of(ServicioEstadisticasImpl.AVISO_ENCUESTAS), resultado.avisos());
        }

        @Test
        @DisplayName("SE-EU-15: una puntuación null no se puede copiar al DTO")
        void puntuacionMedicoNulaEnLista() {
            List<PuntuacionMedico> lista = new ArrayList<>();
            lista.add(null);
            when(encuestas.getPuntuacionesMedicos()).thenReturn(lista);

            assertThrows(NullPointerException.class, () -> servicio().getEstadisticas());
        }

        @Test
        @DisplayName("SE-EU-16: conserva el recuento negativo devuelto por el servicio")
        void conservaRecuentoNegativo() {
            when(pacientes.getNumPacientes()).thenReturn(-1);

            assertEquals(-1, servicio().getEstadisticas().numPacientes());
        }
    }

    @Nested
    @DisplayName("Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu36/servicio-constructor-pairwise.csv",
                delimiter = '|', numLinesToSkip = 1)
        @DisplayName("SC-PW-01..08: combinaciones de dependencias")
        void combinacionesDeDependencias(String id, String tokenPacientes, String tokenDiagnosticas,
                                         String tokenSeguimiento, String tokenCitas, String tokenEncuestas) {
            ServicioPacientes p = "NULL".equals(tokenPacientes) ? null : pacientes;
            ServicioSolicitudes d = "NULL".equals(tokenDiagnosticas) ? null : solicitudesDiagnosticas;
            ServicioSolicitudSeguimiento s = "NULL".equals(tokenSeguimiento) ? null : solicitudesSeguimiento;
            ServicioCitas c = "NULL".equals(tokenCitas) ? null : citas;
            ServicioEncuestas e = "NULL".equals(tokenEncuestas) ? null : encuestas;
            boolean faltaDependencia = p == null || d == null || s == null || c == null || e == null;

            if (faltaDependencia) {
                assertThrows(NullPointerException.class,
                        () -> new ServicioEstadisticasImpl(p, d, s, c, e), id);
            } else {
                assertNotNull(new ServicioEstadisticasImpl(p, d, s, c, e), id);
            }
        }

        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu36/servicio-estadisticas-pairwise.csv",
                delimiter = '|', numLinesToSkip = 1)
        @DisplayName("SE-PW-01..08: fallos aislados por subsistema")
        void combinaResultadosParciales(String id, String pacientesStatus, String diagnosticasStatus,
                                        String seguimientoStatus, String citasStatus, String encuestasStatus) {
            if (pacientesStatus.equals("FALLO")) {
                doThrow(new IllegalStateException("pacientes"))
                        .when(pacientes).getNumPacientes();
            }
            if (diagnosticasStatus.equals("FALLO")) {
                doThrow(new IllegalStateException("diagnosticas"))
                        .when(solicitudesDiagnosticas).getNumSolicitudes();
            }
            if (seguimientoStatus.equals("FALLO")) {
                doThrow(new IllegalStateException("seguimiento"))
                        .when(solicitudesSeguimiento).getNumSolicitudes();
            }
            if (citasStatus.equals("FALLO")) {
                doThrow(new IllegalStateException("citas"))
                        .when(citas).getNumCitas();
            }
            if (encuestasStatus.equals("FALLO")) {
                doThrow(new IllegalStateException("encuestas"))
                        .when(encuestas).getPuntuacionesMedicos();
            }

            Estadisticas resultado = servicio().getEstadisticas();
            List<String> avisosEsperados = new ArrayList<>();
            if (pacientesStatus.equals("FALLO")) {
                avisosEsperados.add(ServicioEstadisticasImpl.AVISO_PACIENTES);
                assertNull(resultado.numPacientes(), id);
            } else {
                assertEquals(7, resultado.numPacientes(), id);
            }
            if (diagnosticasStatus.equals("FALLO")) {
                avisosEsperados.add(ServicioEstadisticasImpl.AVISO_SOLICITUDES_DIAGNOSTICAS);
                assertNull(resultado.numSolicitudesDiagnosticas(), id);
            } else {
                assertEquals(2, resultado.numSolicitudesDiagnosticas(), id);
            }
            if (seguimientoStatus.equals("FALLO")) {
                avisosEsperados.add(ServicioEstadisticasImpl.AVISO_SOLICITUDES_SEGUIMIENTO);
                assertNull(resultado.numSolicitudesSeguimiento(), id);
            } else {
                assertEquals(3, resultado.numSolicitudesSeguimiento(), id);
            }
            if (citasStatus.equals("FALLO")) {
                avisosEsperados.add(ServicioEstadisticasImpl.AVISO_CITAS);
                assertNull(resultado.numCitas(), id);
            } else {
                assertEquals(4, resultado.numCitas(), id);
            }
            if (encuestasStatus.equals("FALLO")) {
                avisosEsperados.add(ServicioEstadisticasImpl.AVISO_ENCUESTAS);
                assertEquals(List.of(), resultado.puntuacionesMedicos(), id);
                assertNull(resultado.puntuacionMedia(), id);
            } else {
                assertEquals(List.of(puntuacionMedico()), resultado.puntuacionesMedicos(), id);
                assertEquals(puntuacionMedia(), resultado.puntuacionMedia(), id);
            }
            assertEquals(avisosEsperados, resultado.avisos(), id);
        }
    }

    private ServicioEstadisticasImpl servicio() {
        return new ServicioEstadisticasImpl(pacientes, solicitudesDiagnosticas,
                solicitudesSeguimiento, citas, encuestas);
    }

    private static Map<PrioridadSolicitud, Integer> prioridades(int urgente, int preferente, int ordinario) {
        Map<PrioridadSolicitud, Integer> resultado = new EnumMap<>(PrioridadSolicitud.class);
        resultado.put(PrioridadSolicitud.URGENTE, urgente);
        resultado.put(PrioridadSolicitud.PREFERENTE, preferente);
        resultado.put(PrioridadSolicitud.ORDINARIO, ordinario);
        return resultado;
    }

    private static Map<EstadoCita, Integer> estados(int asignada, int confirmada,
                                                     int realizada, int cancelada) {
        Map<EstadoCita, Integer> resultado = new EnumMap<>(EstadoCita.class);
        resultado.put(EstadoCita.ASIGNADA, asignada);
        resultado.put(EstadoCita.CONFIRMADA, confirmada);
        resultado.put(EstadoCita.REALIZADA, realizada);
        resultado.put(EstadoCita.CANCELADA, cancelada);
        return resultado;
    }

    private static PuntuacionMedico puntuacionMedico() {
        return new PuntuacionMedico("12345678Z", 4.0, 3.0, 5.0, 4.0, 4.0, 2);
    }

    private static PuntuacionMedia puntuacionMedia() {
        return new PuntuacionMedia(4.0, 3.0, 5.0, 4.0, 4.0, 2);
    }
}
