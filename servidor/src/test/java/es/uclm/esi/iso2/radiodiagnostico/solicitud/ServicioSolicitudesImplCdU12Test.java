package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

class ServicioSolicitudesImplCdU12Test {

    @Nested class EachUse {
        @Test @DisplayName("SP-EU-10")
        void devuelveCatalogoDisponible() {
            assertEquals(CatalogoPruebas.disponibles(), new ServicioSolicitudesImpl(new SolicitudRepositorioEnMemoria()).listarPruebasDisponibles());
        }

        @Test @DisplayName("SP-EU-12")
        void aceptaTodasLasPrioridades() {
            for (PrioridadSolicitud prioridad : PrioridadSolicitud.values()) {
                SolicitudPrueba resultado = servicio(new RepositorioRegistrador()).solicitar(
                        "12345678A", new DatosSolicitudPrueba("00000001R", "TAC", prioridad));
                assertEquals(prioridad, resultado.prioridad());
                assertEquals(EstadoSolicitud.PENDIENTE, resultado.estado());
            }
        }
    }

    @Nested class Pairwise {
        @ParameterizedTest(name = "SP-PW-{index}")
        @CsvFileSource(resources = "/cdu12/servicio-casos.csv", numLinesToSkip = 0)
        void combinacionesPacienteTipoPrioridadYPersistencia(String dni, String tipo, String prioridad,
                                                              boolean fallaRepo, boolean valido) {
            RepositorioRegistrador repo = new RepositorioRegistrador();
            repo.fallar = fallaRepo;
            ServicioSolicitudesImpl servicio = servicio(repo);
            DatosSolicitudPrueba datos = new DatosSolicitudPrueba("00000001R", tipo, prioridad.isEmpty()
                    ? null : PrioridadSolicitud.valueOf(prioridad));
            if (!valido && fallaRepo) {
                assertThrows(DatosSolicitudInvalidosException.class, () -> servicio.solicitar(dni, datos));
                assertTrue(repo.guardadas.isEmpty());
            } else if (fallaRepo && valido) {
                assertThrows(IllegalStateException.class, () -> servicio.solicitar(dni, datos));
            } else if (valido) {
                SolicitudPrueba solicitud = servicio.solicitar(dni, datos);
                assertEquals(dni.trim(), solicitud.dniPaciente());
                assertEquals(tipo.trim(), solicitud.tipoPrueba());
                assertEquals(1, repo.guardadas.size());
            } else {
                assertThrows(DatosSolicitudInvalidosException.class, () -> servicio.solicitar(dni, datos));
                assertTrue(repo.guardadas.isEmpty());
            }
        }
    }

    @Nested class BoundaryValues {
        @Test @DisplayName("SP-VL-01")
        void aceptaTipoDisponibleConEspaciosEnExtremos() {
            SolicitudPrueba s = servicio(new RepositorioRegistrador()).solicitar(
                    "12345678A", new DatosSolicitudPrueba("00000001R", "  Resonancia magnética  ", PrioridadSolicitud.ORDINARIO));
            assertEquals("Resonancia magnética", s.tipoPrueba());
        }
    }

    @Nested class ErrorGuessing {
        @ParameterizedTest(name = "SP-PF-01-{index}")
        @CsvFileSource(resources = "/cdu12/servicio-invalidos.csv", numLinesToSkip = 0)
        void rechazaCamposObligatorios(String dni, String tipo, String prioridad) {
            assertThrows(DatosSolicitudInvalidosException.class, () -> servicio(new RepositorioRegistrador())
                    .solicitar(dni, new DatosSolicitudPrueba("00000001R", tipo,
                            prioridad.equals("NULL") ? null : PrioridadSolicitud.valueOf(prioridad))));
        }

        @Test @DisplayName("SP-PF-02")
        void rechazaObjetoDatosNulo() {
            assertThrows(DatosSolicitudInvalidosException.class,
                    () -> servicio(new RepositorioRegistrador()).solicitar("12345678A", null));
        }

        @Test @DisplayName("SP-PF-03")
        void noPresentaExitoSiFallaPersistencia() {
            RepositorioRegistrador repo = new RepositorioRegistrador();
            repo.fallar = true;
            assertThrows(IllegalStateException.class, () -> servicio(repo).solicitar(
                    "12345678A", new DatosSolicitudPrueba("00000001R", "TAC", PrioridadSolicitud.URGENTE)));
        }
    }

    private static ServicioSolicitudesImpl servicio(SolicitudRepositorio repo) { return new ServicioSolicitudesImpl(repo); }

    private static class RepositorioRegistrador implements SolicitudRepositorio {
        final List<SolicitudPrueba> guardadas = new ArrayList<>();
        boolean fallar;
        public java.util.Optional<SolicitudPrueba> buscarPorId(String id) { return java.util.Optional.empty(); }
        public List<SolicitudPrueba> buscarPorEstado(EstadoSolicitud estado) { return List.of(); }
        public List<SolicitudPrueba> buscarPorPaciente(String dni) { return List.copyOf(guardadas); }
        public void guardar(SolicitudPrueba s) { if (fallar) throw new IllegalStateException("fallo persistencia"); guardadas.add(s); }
        public int contar() { throw new UnsupportedOperationException(); }
        public java.util.Map<PrioridadSolicitud, Integer> contarPorPrioridad() {
            throw new UnsupportedOperationException();
        }
    }
}
