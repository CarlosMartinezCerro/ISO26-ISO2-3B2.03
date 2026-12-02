package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.mockito.ArgumentCaptor;

@DisplayName("CdU20 · ServicioRealizacionPruebaImpl")
class ServicioRealizacionPruebaImplCdU20Test {
    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 11, 30, 10, 0);

    @Nested
    @DisplayName("Each use")
    class EachUse {
        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu20/servicio-each-use.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("S-EU · registra cada estado/incidencia admitido")
        void registraRealizacion(String id, String tokenEstado, String tokenIncidencias, String resultado) {
            EstadoCita estado = EstadoCita.valueOf(tokenEstado);
            CitaRepositorio repositorio = mock(CitaRepositorio.class);
            when(repositorio.buscarPorId("cita-1")).thenReturn(Optional.of(cita(estado)));
            when(repositorio.registrarRealizacion(any(), any())).thenReturn(true);
            ServicioRealizacionPrueba servicio = new ServicioRealizacionPruebaImpl(repositorio);
            DatosRealizacionPrueba datos = switch (tokenIncidencias) {
                case "DTO_NULO" -> null;
                case "NULO" -> new DatosRealizacionPrueba(null);
                case "VACIAS" -> new DatosRealizacionPrueba("");
                case "ESPACIOS" -> new DatosRealizacionPrueba("   ");
                default -> new DatosRealizacionPrueba("Retraso");
            };

            Cita realizada = servicio.registrarRealizacion("cita-1", datos);

            assertEquals(EstadoCita.valueOf(resultado), realizada.estado());
            ArgumentCaptor<Cita> citaCaptor = ArgumentCaptor.forClass(Cita.class);
            ArgumentCaptor<RealizacionPrueba> realizacionCaptor = ArgumentCaptor.forClass(RealizacionPrueba.class);
            verify(repositorio).registrarRealizacion(citaCaptor.capture(), realizacionCaptor.capture());
            assertEquals(EstadoCita.REALIZADA, citaCaptor.getValue().estado());
            String incidenciaEsperada = switch (tokenIncidencias) {
                case "DTO_NULO", "NULO" -> null;
                case "VACIAS" -> "";
                case "ESPACIOS" -> "   ";
                default -> "Retraso";
            };
            assertEquals(new RealizacionPrueba("cita-1", incidenciaEsperada), realizacionCaptor.getValue());
        }

        @Test
        @DisplayName("S-EU-03 · consultar cita devuelve la cita almacenada")
        void consultaCitaExistente() {
            CitaRepositorio repositorio = mock(CitaRepositorio.class);
            when(repositorio.buscarPorId("cita-1")).thenReturn(Optional.of(cita(EstadoCita.ASIGNADA)));

            assertEquals(cita(EstadoCita.ASIGNADA),
                    new ServicioRealizacionPruebaImpl(repositorio).buscarCita("cita-1"));
            verify(repositorio).buscarPorId("cita-1");
        }
    }

    @Nested
    @DisplayName("Pairwise")
    class Pairwise {
        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu20/servicio-pairwise.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("SR-PW · estado, incidencias y respuesta del repositorio")
        void combinaFactores(String id, String tokenEstado, String tokenIncidencias,
                             String tokenPersistencia, String resultado) {
            CitaRepositorio repositorio = mock(CitaRepositorio.class);
            EstadoCita estado = EstadoCita.valueOf(tokenEstado);
            Cita inicial = cita(estado);
            when(repositorio.buscarPorId("cita-1")).thenReturn(Optional.of(inicial));
            if (tokenPersistencia.equals("EXITO")) {
                when(repositorio.registrarRealizacion(any(), any())).thenReturn(true);
            } else if (tokenPersistencia.startsWith("FALSE")) {
                when(repositorio.registrarRealizacion(any(), any())).thenReturn(false);
                Optional<Cita> trasFallo = switch (tokenPersistencia) {
                    case "FALSE_ELEGIBLE" -> Optional.of(inicial);
                    case "FALSE_AUSENTE" -> Optional.empty();
                    case "FALSE_ESTADO" -> Optional.of(cita(EstadoCita.REALIZADA));
                    default -> throw new IllegalArgumentException(tokenPersistencia);
                };
                when(repositorio.buscarPorId("cita-1")).thenReturn(Optional.of(inicial), trasFallo);
            } else if (tokenPersistencia.equals("EXCEPCION")) {
                when(repositorio.registrarRealizacion(any(), any()))
                        .thenThrow(new IllegalStateException("fallo persistencia"));
            }
            ServicioRealizacionPrueba servicio = new ServicioRealizacionPruebaImpl(repositorio);
            DatosRealizacionPrueba datos = tokenIncidencias.equals("NULA")
                    ? new DatosRealizacionPrueba(null) : new DatosRealizacionPrueba("Retraso");

            comprobarResultado(servicio, "cita-1", datos, resultado);

            if (tokenEstado.equals("REALIZADA")) {
                verify(repositorio, never()).registrarRealizacion(any(), any());
            } else {
                verify(repositorio).registrarRealizacion(any(), any());
            }
        }
    }

    @Nested
    @DisplayName("Clases inválidas")
    class InvalidEquivalence {
        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu20/servicio-busqueda.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("S-BU · valida id antes de consultar cita")
        void buscarCitaConIdInvalido(String id, String tokenId) {
            CitaRepositorio repositorio = mock(CitaRepositorio.class);
            ServicioRealizacionPrueba servicio = new ServicioRealizacionPruebaImpl(repositorio);
            String idCita = switch (tokenId) {
                case "NULL" -> null;
                case "VACIO" -> "";
                default -> "   ";
            };

            assertThrows(DatosRealizacionInvalidosException.class, () -> servicio.buscarCita(idCita));
            verifyNoInteractions(repositorio);
        }

        @Test
        @DisplayName("S-CT-01 · repositorio null se rechaza al construir el servicio")
        void repositorioObligatorio() {
            assertThrows(NullPointerException.class, () -> new ServicioRealizacionPruebaImpl(null));
        }
    }

    @Nested
    @DisplayName("Conjetura de errores")
    class ErrorGuessing {
        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu20/servicio-error-guessing.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("S-EU · rechaza entrada inválida, carrera o fallo de persistencia")
        void rechazaEntrada(String id, String tokenId, String resultado) {
            CitaRepositorio repositorio = mock(CitaRepositorio.class);
            ServicioRealizacionPrueba servicio = new ServicioRealizacionPruebaImpl(repositorio);
            String idCita = switch (tokenId) {
                case "NULL" -> null;
                case "VACIO" -> "";
                case "ESPACIOS" -> "   ";
                case "DESCONOCIDA" -> "desconocida";
                default -> "cita-1";
            };
            Cita inicial = cita(EstadoCita.valueOf(tokenId.equals("ESTADO") ? "REALIZADA" : "ASIGNADA"));
            if (tokenId.equals("ESTADO")) {
                when(repositorio.buscarPorId("cita-1")).thenReturn(Optional.of(inicial));
            } else if (tokenId.equals("DESCONOCIDA")) {
                when(repositorio.buscarPorId("desconocida")).thenReturn(Optional.empty());
            } else if (resultado.equals("FALSE_ELEGIBLE")) {
                when(repositorio.buscarPorId("cita-1")).thenReturn(Optional.of(inicial), Optional.of(inicial));
                when(repositorio.registrarRealizacion(any(), any())).thenReturn(false);
            } else if (resultado.equals("FALSE_AUSENTE")) {
                when(repositorio.buscarPorId("cita-1")).thenReturn(Optional.of(inicial), Optional.empty());
                when(repositorio.registrarRealizacion(any(), any())).thenReturn(false);
            } else if (resultado.equals("FALSE_ESTADO")) {
                when(repositorio.buscarPorId("cita-1")).thenReturn(Optional.of(inicial),
                        Optional.of(cita(EstadoCita.REALIZADA)));
                when(repositorio.registrarRealizacion(any(), any())).thenReturn(false);
            } else if (resultado.equals("EXCEPCION")) {
                when(repositorio.buscarPorId("cita-1")).thenReturn(Optional.of(inicial));
                when(repositorio.registrarRealizacion(any(), any()))
                        .thenThrow(new IllegalStateException("fallo persistencia"));
            }

            Class<? extends RuntimeException> esperado = switch (resultado) {
                case "ID_INVALIDO" -> DatosRealizacionInvalidosException.class;
                case "CITA_INEXISTENTE" -> CitaNoEncontradaException.class;
                case "ESTADO_NO_PERMITIDO", "FALSE_ESTADO" -> EstadoCitaNoRealizableException.class;
                case "FALSE_ELEGIBLE", "EXCEPCION" -> IllegalStateException.class;
                default -> CitaNoEncontradaException.class;
            };
            assertThrows(esperado, () -> servicio.registrarRealizacion(idCita, null));
            if (resultado.equals("ID_INVALIDO")) {
                verifyNoInteractions(repositorio);
            } else if (resultado.equals("CITA_INEXISTENTE") || resultado.equals("ESTADO_NO_PERMITIDO")) {
                verify(repositorio, never()).registrarRealizacion(any(), any());
            } else {
                verify(repositorio).registrarRealizacion(any(), any());
            }
        }
    }

    private static void comprobarResultado(ServicioRealizacionPrueba servicio, String id,
                                           DatosRealizacionPrueba datos, String resultado) {
        switch (resultado) {
            case "REALIZADA" -> assertEquals(EstadoCita.REALIZADA,
                    servicio.registrarRealizacion(id, datos).estado());
            case "FALSE_ELEGIBLE" -> assertThrows(IllegalStateException.class,
                    () -> servicio.registrarRealizacion(id, datos));
            case "FALSE_AUSENTE" -> assertThrows(CitaNoEncontradaException.class,
                    () -> servicio.registrarRealizacion(id, datos));
            case "FALSE_ESTADO", "NO_INVOCADO" -> assertThrows(EstadoCitaNoRealizableException.class,
                    () -> servicio.registrarRealizacion(id, datos));
            case "EXCEPCION" -> assertThrows(IllegalStateException.class,
                    () -> servicio.registrarRealizacion(id, datos));
            default -> throw new IllegalArgumentException(resultado);
        }
    }

    private static Cita cita(EstadoCita estado) {
        return new Cita("cita-1", "sol-1", "12345678A", "RM", FECHA, "Sala 1", estado);
    }
}
