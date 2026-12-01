package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU20 · ServicioRealizacionPruebaImpl")
class ServicioRealizacionPruebaImplCdU20Test {
    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 11, 30, 10, 0);

    @Nested
    @DisplayName("Each use")
    class EachUse {
        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu20/servicio-each-use.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("S-EU · actualiza la cita y guarda las incidencias opcionales")
        void registraRealizacion(String id, String tokenEstado, String tokenIncidencias, String resultado) {
            EstadoCita estado = EstadoCita.valueOf(tokenEstado);
            CitaRepositorioEnMemoria repositorio = new CitaRepositorioEnMemoria();
            repositorio.guardar(cita(estado));
            ServicioRealizacionPrueba servicio = new ServicioRealizacionPruebaImpl(repositorio);

            Cita realizada = servicio.registrarRealizacion("cita-1", tokenIncidencias.equals("NULO")
                    ? null : new DatosRealizacionPrueba("Retraso"));

            assertEquals(EstadoCita.valueOf(resultado), realizada.estado());
            assertEquals(EstadoCita.REALIZADA, repositorio.buscarPorId("cita-1").orElseThrow().estado());
            if (tokenIncidencias.equals("NULO")) {
                assertNull(repositorio.buscarRealizacionPorCita("cita-1").orElseThrow().incidencias());
            } else {
                assertEquals("Retraso", repositorio.buscarRealizacionPorCita("cita-1").orElseThrow().incidencias());
            }
        }

        @Test
        @DisplayName("S-EU-03 · consultar cita devuelve la cita del repositorio")
        void consultaCitaExistente() {
            CitaRepositorioEnMemoria repositorio = new CitaRepositorioEnMemoria();
            repositorio.guardar(cita(EstadoCita.ASIGNADA));

            assertEquals(cita(EstadoCita.ASIGNADA), new ServicioRealizacionPruebaImpl(repositorio).buscarCita("cita-1"));
        }
    }

    @Nested
    @DisplayName("Pairwise")
    class Pairwise {
        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu20/servicio-pairwise.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("S-PW · combina existencia, estado e incidencias")
        void combinaFactores(String id, String tokenExistencia, String tokenEstado,
                             String tokenIncidencias, String resultado) {
            CitaRepositorioEnMemoria repositorio = new CitaRepositorioEnMemoria();
            if (tokenExistencia.equals("SI")) {
                EstadoCita estado = tokenEstado.equals("PERMITIDO") ? EstadoCita.ASIGNADA : EstadoCita.REALIZADA;
                repositorio.guardar(cita(estado));
            }
            ServicioRealizacionPrueba servicio = new ServicioRealizacionPruebaImpl(repositorio);
            DatosRealizacionPrueba datos = tokenIncidencias.equals("TEXTO")
                    ? new DatosRealizacionPrueba("Retraso") : null;

            if (resultado.equals("REALIZADA")) {
                assertEquals(EstadoCita.REALIZADA, servicio.registrarRealizacion("cita-1", datos).estado());
            } else if (resultado.equals("ESTADO_NO_PERMITIDO")) {
                assertThrows(EstadoCitaNoRealizableException.class,
                        () -> servicio.registrarRealizacion("cita-1", datos));
            } else {
                assertThrows(CitaNoEncontradaException.class,
                        () -> servicio.registrarRealizacion("desconocida", datos));
            }
        }
    }

    @Nested
    @DisplayName("Conjetura de errores y clases inválidas")
    class ErrorGuessing {
        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu20/servicio-error-guessing.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("S-CJ · rechaza identificador, cita o estado no válido")
        void rechazaEntradaInvalida(String id, String tokenId, String tokenEstado, String resultado) {
            CitaRepositorioEnMemoria repositorio = new CitaRepositorioEnMemoria();
            if (!tokenEstado.equals("NA")) {
                repositorio.guardar(cita(EstadoCita.valueOf(tokenEstado)));
            }
            ServicioRealizacionPrueba servicio = new ServicioRealizacionPruebaImpl(repositorio);

            switch (resultado) {
                case "ID_INVALIDO" -> assertThrows(DatosRealizacionInvalidosException.class,
                        () -> servicio.registrarRealizacion("   ", null));
                case "CITA_INEXISTENTE" -> assertThrows(CitaNoEncontradaException.class,
                        () -> servicio.registrarRealizacion("desconocida", null));
                default -> assertThrows(EstadoCitaNoRealizableException.class,
                        () -> servicio.registrarRealizacion("cita-1", null));
            }
        }

        @Test
        @DisplayName("S-CJ-04 · el fallo del repositorio no se presenta como realización correcta")
        void propagaFalloDePersistencia() {
            CitaRepositorio repositorio = mock(CitaRepositorio.class);
            when(repositorio.buscarPorId("cita-1")).thenReturn(Optional.of(cita(EstadoCita.ASIGNADA)));
            when(repositorio.registrarRealizacion(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                    .thenThrow(new IllegalStateException("fallo persistencia"));
            ServicioRealizacionPrueba servicio = new ServicioRealizacionPruebaImpl(repositorio);

            assertThrows(IllegalStateException.class,
                    () -> servicio.registrarRealizacion("cita-1", null));
        }
    }

    private static Cita cita(EstadoCita estado) {
        return new Cita("cita-1", "sol-1", "12345678A", "RM", FECHA, "Sala 1", estado);
    }
}
