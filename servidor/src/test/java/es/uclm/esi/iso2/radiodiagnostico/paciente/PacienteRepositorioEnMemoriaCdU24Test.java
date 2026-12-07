package es.uclm.esi.iso2.radiodiagnostico.paciente;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU24 · PacienteRepositorioEnMemoria")
class PacienteRepositorioEnMemoriaCdU24Test {

    private static final String DNI = "12345678Z";
    private static final Paciente PACIENTE =
            new Paciente(DNI, "Ana", "Pérez Ruiz", LocalDate.of(1985, 3, 2), "600000000");

    @Nested
    @DisplayName("ME · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("ME-EU-01 a ME-EU-03 · eliminar clave")
        @CsvFileSource(resources = "/cdu24/repositorio-memoria-baja.csv", numLinesToSkip = 1)
        void eliminarEachUse(String id, String codigoDni, boolean existe, String esperado) {
            PacienteRepositorioEnMemoria repositorio = new PacienteRepositorioEnMemoria();
            if (existe) {
                repositorio.guardar(PACIENTE);
            }
            String dni = switch (codigoDni) {
                case "PRESENTE", "AUSENTE" -> DNI;
                case "NULL" -> null;
                default -> throw new IllegalArgumentException(codigoDni);
            };

            if (esperado.equals("NPE")) {
                assertThrows(NullPointerException.class, () -> repositorio.eliminar(dni), id);
                assertEquals(existe ? Optional.of(PACIENTE) : Optional.empty(),
                        repositorio.buscarPorDni(DNI), id);
            } else {
                assertEquals(Boolean.parseBoolean(esperado), repositorio.eliminar(dni), id);
                assertEquals(Optional.empty(), repositorio.buscarPorDni(DNI), id);
            }
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("ME-EU-06 · eliminación idempotente por resultado")
        @CsvFileSource(resources = "/cdu24/repositorio-memoria-repetida.csv", numLinesToSkip = 1)
        void eliminarRepetido(String id, String esperadoPrimero, String esperadoSegundo) {
            PacienteRepositorioEnMemoria repositorio = new PacienteRepositorioEnMemoria();
            repositorio.guardar(PACIENTE);

            assertEquals(Boolean.parseBoolean(esperadoPrimero), repositorio.eliminar(DNI), id);
            assertEquals(Boolean.parseBoolean(esperadoSegundo), repositorio.eliminar(DNI), id);
            assertEquals(Optional.empty(), repositorio.buscarPorDni(DNI), id);
        }
    }

    @Nested
    @DisplayName("ME · Valores límite")
    class ValoresLimite {

        @ParameterizedTest(name = "{0}")
        @DisplayName("ME-EU-04 a ME-EU-05 · DNI vacío o de un carácter")
        @CsvFileSource(resources = "/cdu24/repositorio-memoria-limites.csv", numLinesToSkip = 1)
        void clavesNoValidadas(String id, String codigoDni, boolean otraClavePresente) {
            PacienteRepositorioEnMemoria repositorio = new PacienteRepositorioEnMemoria();
            if (otraClavePresente) {
                repositorio.guardar(PACIENTE);
            }
            String dni = codigoDni.equals("EMPTY") ? "" : codigoDni;

            assertEquals(false, repositorio.eliminar(dni), id);
            assertEquals(otraClavePresente ? Optional.of(PACIENTE) : Optional.empty(),
                    repositorio.buscarPorDni(DNI), id);
        }
    }

    @Nested
    @DisplayName("ME · Conjetura de errores")
    class ConjeturaErrores {

        @ParameterizedTest(name = "{0}")
        @DisplayName("ME-EU-03 · DNI nulo no modifica el mapa")
        @CsvFileSource(resources = "/cdu24/repositorio-memoria-nulo.csv", numLinesToSkip = 1)
        void dniNulo(String id, boolean existe) {
            PacienteRepositorioEnMemoria repositorio = new PacienteRepositorioEnMemoria();
            if (existe) {
                repositorio.guardar(PACIENTE);
            }

            assertThrows(NullPointerException.class, () -> repositorio.eliminar(null), id);
            assertEquals(existe ? Optional.of(PACIENTE) : Optional.empty(),
                    repositorio.buscarPorDni(DNI), id);
        }
    }
}
