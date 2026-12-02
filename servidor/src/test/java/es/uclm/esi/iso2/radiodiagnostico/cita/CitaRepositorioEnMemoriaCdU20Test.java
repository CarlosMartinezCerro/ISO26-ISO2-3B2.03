package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU20 · CitaRepositorioEnMemoria")
class CitaRepositorioEnMemoriaCdU20Test {
    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 11, 30, 10, 0);

    @Nested
    @DisplayName("Each use")
    class EachUse {
        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu20/repositorio-memoria-each-use.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("RM-EU · registra y consulta una realización")
        void registraYConsulta(String id, String tokenEstado, String tokenIncidencias) {
            CitaRepositorioEnMemoria repositorio = new CitaRepositorioEnMemoria();
            EstadoCita estado = EstadoCita.valueOf(tokenEstado);
            String incidencias = tokenIncidencias.equals("NULA") ? null : "Retraso";
            repositorio.guardar(cita(estado));

            assertTrue(repositorio.registrarRealizacion(cita(EstadoCita.REALIZADA),
                    new RealizacionPrueba("cita-1", incidencias)));

            assertEquals(cita(EstadoCita.REALIZADA), repositorio.buscarPorId("cita-1").orElseThrow());
            assertEquals(1, repositorio.buscarPorDniPaciente("12345678A").size());
            assertEquals(new RealizacionPrueba("cita-1", incidencias),
                    repositorio.buscarRealizacionPorCita("cita-1").orElseThrow());
        }

        @Test
        @DisplayName("RM-EU-04 · consultar id sin realización devuelve Optional vacío")
        void buscaRealizacionAusente() {
            CitaRepositorioEnMemoria repositorio = new CitaRepositorioEnMemoria();
            assertTrue(repositorio.buscarRealizacionPorCita("cita-1").isEmpty());
        }

        @Test
        @DisplayName("RM-EU-03 · consulta devuelve el registro previamente asociado")
        void buscaRealizacionPresente() {
            CitaRepositorioEnMemoria repositorio = new CitaRepositorioEnMemoria();
            repositorio.guardar(cita(EstadoCita.ASIGNADA));
            RealizacionPrueba registro = new RealizacionPrueba("cita-1", "Retraso");
            assertTrue(repositorio.registrarRealizacion(cita(EstadoCita.REALIZADA), registro));

            assertEquals(registro, repositorio.buscarRealizacionPorCita("cita-1").orElseThrow());
        }
    }

    @Nested
    @DisplayName("Conjetura de errores")
    class ErrorGuessing {
        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu20/repositorio-memoria-rechazos.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("RM-CJ · una cita ausente o no elegible no se registra")
        void rechazaCita(String id, String tokenExistencia, String tokenEstado) {
            CitaRepositorioEnMemoria repositorio = new CitaRepositorioEnMemoria();
            if (tokenExistencia.equals("EXISTE")) {
                repositorio.guardar(cita(EstadoCita.valueOf(tokenEstado)));
            }

            assertFalse(repositorio.registrarRealizacion(cita(EstadoCita.REALIZADA),
                    new RealizacionPrueba("cita-1", null)));

            assertEquals(tokenExistencia.equals("EXISTE"), repositorio.buscarPorId("cita-1").isPresent());
            assertTrue(repositorio.buscarRealizacionPorCita("cita-1").isEmpty());
            if (tokenExistencia.equals("EXISTE")) {
                assertEquals(EstadoCita.valueOf(tokenEstado), repositorio.buscarPorId("cita-1").orElseThrow().estado());
            }
        }

        @Test
        @DisplayName("RM-CJ-03 · el segundo registro de la cita realizada devuelve false")
        void noDuplicaRealizacion() {
            CitaRepositorioEnMemoria repositorio = new CitaRepositorioEnMemoria();
            repositorio.guardar(cita(EstadoCita.ASIGNADA));
            RealizacionPrueba original = new RealizacionPrueba("cita-1", "Primera");
            assertTrue(repositorio.registrarRealizacion(cita(EstadoCita.REALIZADA), original));

            assertFalse(repositorio.registrarRealizacion(cita(EstadoCita.REALIZADA),
                    new RealizacionPrueba("cita-1", "Segunda")));

            assertEquals(original, repositorio.buscarRealizacionPorCita("cita-1").orElseThrow());
            assertEquals(EstadoCita.REALIZADA, repositorio.buscarPorId("cita-1").orElseThrow().estado());
        }

        @Test
        @DisplayName("RM-CJ-04 · cita nula lanza NullPointerException")
        void citaNula() {
            CitaRepositorioEnMemoria repositorio = new CitaRepositorioEnMemoria();
            assertThrows(NullPointerException.class, () -> repositorio.registrarRealizacion(null,
                    new RealizacionPrueba("cita-1", null)));
        }

        @Test
        @DisplayName("RM-CJ-05 · realización nula lanza NullPointerException")
        void realizacionNula() {
            CitaRepositorioEnMemoria repositorio = new CitaRepositorioEnMemoria();
            assertThrows(NullPointerException.class, () -> repositorio.registrarRealizacion(
                    cita(EstadoCita.REALIZADA), null));
        }

        @Test
        @DisplayName("RM-CJ-06 · ids incompatibles lanzan IllegalArgumentException")
        void idsIncompatibles() {
            CitaRepositorioEnMemoria repositorio = new CitaRepositorioEnMemoria();
            repositorio.guardar(cita(EstadoCita.ASIGNADA));
            assertThrows(IllegalArgumentException.class, () -> repositorio.registrarRealizacion(
                    cita(EstadoCita.REALIZADA), new RealizacionPrueba("otra-cita", null)));
            assertEquals(EstadoCita.ASIGNADA, repositorio.buscarPorId("cita-1").orElseThrow().estado());
            assertTrue(repositorio.buscarRealizacionPorCita("cita-1").isEmpty());
        }
    }

    private static Cita cita(EstadoCita estado) {
        return new Cita("cita-1", "sol-1", "12345678A", "RM", FECHA, "Sala 1", estado);
    }
}
