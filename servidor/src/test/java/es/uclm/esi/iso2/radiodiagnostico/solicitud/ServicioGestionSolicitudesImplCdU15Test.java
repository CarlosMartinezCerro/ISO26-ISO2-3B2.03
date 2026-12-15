package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.radiodiagnostico.prueba.EstadoRepeticionSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.PeriodicidadSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.RepeticionSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.RegistroMedicosSimulado;
import es.uclm.esi.iso2.radiodiagnostico.prueba.SolicitudSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.SolicitudSeguimientoRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.prueba.UnidadPeriodicidad;
import es.uclm.esi.iso2.radiodiagnostico.prueba.UsuarioNoMedicoException;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ServicioGestionSolicitudesImplCdU15Test {
    private static final String MEDICO = "00000001R";
    private SolicitudRepositorioEnMemoria diagnosticas;
    private SolicitudSeguimientoRepositorioEnMemoria seguimientos;
    private ServicioGestionSolicitudesImpl servicio;

    @BeforeEach
    void preparar() {
        diagnosticas = new SolicitudRepositorioEnMemoria();
        seguimientos = new SolicitudSeguimientoRepositorioEnMemoria();
        servicio = new ServicioGestionSolicitudesImpl(diagnosticas, seguimientos,
                new RegistroMedicosSimulado(Set.of(MEDICO, "00000002W")));
    }

    @Nested
    class CancelacionDiagnostica {
        @Test
        @DisplayName("SG-EU-01")
        void cancelaPendienteYConservaElRestoDeDatos() {
            SolicitudPrueba original = diagnostica("SOL-1", MEDICO, EstadoSolicitud.PENDIENTE);
            diagnosticas.guardar(original);

            servicio.cancelarSolicitud(MEDICO, "SOL-1");

            SolicitudPrueba guardada = diagnosticas.buscarPorId("SOL-1").orElseThrow();
            assertEquals(EstadoSolicitud.CANCELADA, guardada.estado());
            assertEquals(original.dniPaciente(), guardada.dniPaciente());
            assertEquals(original.dniMedico(), guardada.dniMedico());
            assertEquals(original.tipoPrueba(), guardada.tipoPrueba());
            assertEquals(original.prioridad(), guardada.prioridad());
        }

        @Test
        @DisplayName("SG-CE-01")
        void noCancelaSolicitudDeOtroMedico() {
            diagnosticas.guardar(diagnostica("SOL-1", "00000002W", EstadoSolicitud.PENDIENTE));
            assertThrows(SolicitudAjenaException.class,
                    () -> servicio.cancelarSolicitud(MEDICO, "SOL-1"));
            assertEquals(EstadoSolicitud.PENDIENTE,
                    diagnosticas.buscarPorId("SOL-1").orElseThrow().estado());
        }

        @Test
        @DisplayName("SG-CE-02")
        void rechazaEstadosNoPendientesYOperacionesRepetidas() {
            for (EstadoSolicitud estado : List.of(EstadoSolicitud.CITADA, EstadoSolicitud.CANCELADA)) {
                diagnosticas.guardar(diagnostica("SOL-" + estado, MEDICO, estado));
                assertThrows(EstadoSolicitudNoCancelableException.class,
                        () -> servicio.cancelarSolicitud(MEDICO, "SOL-" + estado));
            }
            diagnosticas.guardar(diagnostica("SOL-3", MEDICO, EstadoSolicitud.PENDIENTE));
            servicio.cancelarSolicitud(MEDICO, "SOL-3");
            assertThrows(EstadoSolicitudNoCancelableException.class,
                    () -> servicio.cancelarSolicitud(MEDICO, "SOL-3"));
        }

        @Test
        @DisplayName("SG-CE-03")
        void rechazaMedicoDesconocidoSolicitudAusenteEIdentificadorVacio() {
            assertThrows(UsuarioNoMedicoException.class,
                    () -> servicio.cancelarSolicitud("00000009X", "SOL-1"));
            assertThrows(SolicitudNoEncontradaException.class,
                    () -> servicio.cancelarSolicitud(MEDICO, "SOL-404"));
            assertThrows(DatosGestionSolicitudesInvalidosException.class,
                    () -> servicio.cancelarSolicitud(MEDICO, " "));
        }
    }

    @Nested
    class CancelacionSeguimiento {
        @Test
        @DisplayName("SG-EU-02")
        void cancelaSoloLaRepeticionSeleccionada() {
            SolicitudSeguimiento original = seguimiento();
            seguimientos.guardar(original);

            servicio.cancelarRepeticionSeguimiento(MEDICO, "SEG-1", "SEG-1-1");

            SolicitudSeguimiento guardada = seguimientos.buscarPorId("SEG-1").orElseThrow();
            assertEquals(EstadoRepeticionSeguimiento.CANCELADA, guardada.repeticiones().get(0).estado());
            assertEquals(EstadoRepeticionSeguimiento.PENDIENTE_CITA, guardada.repeticiones().get(1).estado());
            assertEquals(original.dniPaciente(), guardada.dniPaciente());
            assertEquals(original.dniMedico(), guardada.dniMedico());
        }

        @Test
        @DisplayName("SG-CE-04")
        void rechazaSeguimientoAjenoInexistenteYRepeticionNoPendiente() {
            seguimientos.guardar(seguimiento());
            assertThrows(SolicitudAjenaException.class,
                    () -> servicio.cancelarRepeticionSeguimiento("00000002W", "SEG-1", "SEG-1-1"));
            assertThrows(RepeticionNoEncontradaException.class,
                    () -> servicio.cancelarRepeticionSeguimiento(MEDICO, "SEG-1", "SEG-404"));
            assertThrows(SolicitudNoEncontradaException.class,
                    () -> servicio.cancelarRepeticionSeguimiento(MEDICO, "SEG-404", "SEG-404-1"));
            servicio.cancelarRepeticionSeguimiento(MEDICO, "SEG-1", "SEG-1-1");
            assertThrows(EstadoSolicitudNoCancelableException.class,
                    () -> servicio.cancelarRepeticionSeguimiento(MEDICO, "SEG-1", "SEG-1-1"));
        }

        @Test
        @DisplayName("SG-EG-01")
        void rechazaCitadaYDatosObligatoriosAusentes() {
            SolicitudSeguimiento citada = seguimiento().conRepeticiones(List.of(
                    repeticion("SEG-1-1", EstadoRepeticionSeguimiento.CITADA)));
            seguimientos.guardar(citada);
            assertThrows(EstadoSolicitudNoCancelableException.class,
                    () -> servicio.cancelarRepeticionSeguimiento(MEDICO, "SEG-1", "SEG-1-1"));
            assertThrows(DatosGestionSolicitudesInvalidosException.class,
                    () -> servicio.cancelarRepeticionSeguimiento(MEDICO, "SEG-1", " "));
        }

        @Test
        @DisplayName("SG-EG-02")
        void noPresentaExitoSiFallaElGuardadoDelSeguimiento() {
            var base = new SolicitudSeguimientoRepositorioEnMemoria();
            base.guardar(seguimiento());
            es.uclm.esi.iso2.radiodiagnostico.prueba.SolicitudSeguimientoRepositorio fallo =
                    new es.uclm.esi.iso2.radiodiagnostico.prueba.SolicitudSeguimientoRepositorio() {
                        public java.util.Optional<SolicitudSeguimiento> buscarPorId(String id) {
                            return base.buscarPorId(id);
                        }
                        public List<SolicitudSeguimiento> buscarTodas() {
                            return base.buscarTodas();
                        }
                        public List<SolicitudSeguimiento> buscarPorMedico(String dni) {
                            return base.buscarPorMedico(dni);
                        }
                        public List<SolicitudSeguimiento> buscarPorPaciente(String dni) {
                            return base.buscarPorPaciente(dni);
                        }
                        public void guardar(SolicitudSeguimiento solicitud) {
                            throw new IllegalStateException("fallo de persistencia");
                        }
                        public int contar() { throw new UnsupportedOperationException(); }
                        public java.util.Map<PrioridadSolicitud, Integer> contarPorPrioridad() {
                            throw new UnsupportedOperationException();
                        }
                    };
            ServicioGestionSolicitudesImpl servicioConFallo = new ServicioGestionSolicitudesImpl(
                    diagnosticas, fallo, new RegistroMedicosSimulado(Set.of(MEDICO)));

            assertThrows(IllegalStateException.class, () -> servicioConFallo
                    .cancelarRepeticionSeguimiento(MEDICO, "SEG-1", "SEG-1-1"));
        }
    }

    private static SolicitudPrueba diagnostica(String id, String medico, EstadoSolicitud estado) {
        return new SolicitudPrueba(id, "12345678A", medico, "TAC", PrioridadSolicitud.URGENTE, estado);
    }

    private static SolicitudSeguimiento seguimiento() {
        return new SolicitudSeguimiento("SEG-1", "12345678A", MEDICO, "TAC", "indicación",
                "justificación", PrioridadSolicitud.URGENTE,
                new PeriodicidadSeguimiento(1, UnidadPeriodicidad.MESES), LocalDate.of(2026, 12, 4),
                2, null, List.of(repeticion("SEG-1-1", EstadoRepeticionSeguimiento.PENDIENTE_CITA),
                        repeticion("SEG-1-2", EstadoRepeticionSeguimiento.PENDIENTE_CITA)));
    }

    private static RepeticionSeguimiento repeticion(String id, EstadoRepeticionSeguimiento estado) {
        return new RepeticionSeguimiento(id, "SEG-1", id.endsWith("1") ? 1 : 2,
                LocalDate.of(2026, 12, 4), estado);
    }
}
