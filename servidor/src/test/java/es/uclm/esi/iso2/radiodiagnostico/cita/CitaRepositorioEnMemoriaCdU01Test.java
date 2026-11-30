package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU01 · CitaRepositorioEnMemoria")
class CitaRepositorioEnMemoriaCdU01Test {

    private static final String DNI_1 = "12345678Z";
    private static final String DNI_2 = "00000000T";
    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 1, 10, 0);

    @Nested
    @DisplayName("Each use")
    class EachUse {
        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu01/rm-each-use.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("RM-EU · filtra por DNI y conserva el orden")
        void devuelveSoloLasCitasDelDni(String id, String tokenDni, String idsEsperados) {
            CitaRepositorioEnMemoria repositorio = repositorioConCitas();
            String dni = switch (tokenDni) {
                case "D1" -> DNI_1;
                case "D2" -> DNI_2;
                default -> "99999999R";
            };
            List<String> esperados = idsEsperados == null || idsEsperados.isBlank()
                    ? List.of()
                    : List.of(idsEsperados.split("\\|"));

            List<String> resultado = repositorio.buscarPorDniPaciente(dni).stream()
                    .map(Cita::id)
                    .toList();

            assertEquals(esperados, resultado);
        }
    }

    @Nested
    @DisplayName("Conjetura de errores")
    class ErrorGuessing {
        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu01/rm-error-guessing.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("RM-CJ · DNI nulo o en blanco no encuentra citas")
        void dniNuloOVacioNoEncuentra(String id, String tokenDni) {
            CitaRepositorioEnMemoria repositorio = repositorioConCitas();
            String dni = switch (tokenDni) {
                case "NULL" -> null;
                case "VACIO" -> "";
                default -> "   ";
            };

            assertEquals(List.of(), repositorio.buscarPorDniPaciente(dni));
        }

        @org.junit.jupiter.api.Test
        @DisplayName("RM-CJ-04 · cita nula en la colección provoca NullPointerException")
        void citaNulaEnColeccion() {
            CitaRepositorioEnMemoria repositorio = new CitaRepositorioEnMemoria();
            repositorio.guardar(null);

            assertThrows(NullPointerException.class,
                    () -> repositorio.buscarPorDniPaciente(DNI_1));
        }
    }

    private static CitaRepositorioEnMemoria repositorioConCitas() {
        CitaRepositorioEnMemoria repositorio = new CitaRepositorioEnMemoria();
        repositorio.guardar(cita("CITA-1", DNI_1));
        repositorio.guardar(cita("CITA-2", DNI_2));
        repositorio.guardar(cita("CITA-3", DNI_1));
        return repositorio;
    }

    private static Cita cita(String id, String dni) {
        return new Cita(id, "SOL-" + id, dni, "Radiografía", FECHA,
                "SALA-1", EstadoCita.ASIGNADA);
    }
}
