package es.uclm.esi.iso2.radiodiagnostico.paciente;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU24 · ServicioPacientesImpl")
class ServicioPacientesImplCdU24Test {

    private static final String DNI = "12345678Z";
    private static final Paciente PACIENTE =
            new Paciente(DNI, "Ana", "Pérez Ruiz", LocalDate.of(1985, 3, 2), "600000000");

    @Nested
    @DisplayName("SV · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SV-EU-01 a SV-EU-09 · baja según DNI y repositorio")
        @CsvFileSource(resources = "/cdu24/servicio-baja.csv", numLinesToSkip = 1)
        void bajaEachUse(String id, String codigoDni, String modoRepositorio, String esperado) {
            RepositorioFalso repositorio = new RepositorioFalso(modoRepositorio);
            ServicioPacientesImpl servicio = new ServicioPacientesImpl(repositorio);
            String dni = dni(codigoDni);

            switch (esperado) {
                case "OK" -> assertEquals(PACIENTE, servicio.darDeBaja(dni), id);
                case "DATOS_INVALIDOS" ->
                    assertThrows(DatosInvalidosException.class, () -> servicio.darDeBaja(dni), id);
                case "NO_ENCONTRADO" ->
                    assertThrows(PacienteNoEncontradoException.class, () -> servicio.darDeBaja(dni), id);
                case "ASOCIADOS" ->
                    assertThrows(PacienteConDatosAsociadosException.class, () -> servicio.darDeBaja(dni), id);
                case "PERSISTENCIA" ->
                    assertThrows(IllegalStateException.class, () -> servicio.darDeBaja(dni), id);
                default -> throw new IllegalArgumentException(esperado);
            }

            if (codigoDni.equals("NULL") || codigoDni.equals("BLANCO")) {
                assertEquals(0, repositorio.busquedas, id);
                assertEquals(0, repositorio.eliminaciones, id);
            } else {
                assertEquals(1, repositorio.busquedas, id);
                assertEquals("NORMAL".equals(codigoDni) ? DNI : "MINUSCULA_ESPACIOS".equals(codigoDni)
                        ? DNI : "AUSENTE".equals(codigoDni) ? "87654321X" : "X",
                        repositorio.ultimoDni, id);
                assertEquals(modoRepositorio.equals("AUSENTE") ? 0 : 1,
                        repositorio.eliminaciones, id);
            }
        }

        @Test
        @DisplayName("SV-EU-10 · repositorio nulo")
        void repositorioNulo() {
            assertThrows(NullPointerException.class,
                    () -> new ServicioPacientesImpl(null, Clock.systemDefaultZone()));
        }

        @Test
        @DisplayName("SV-EU-11 · reloj nulo")
        void relojNulo() {
            assertThrows(NullPointerException.class, () -> new ServicioPacientesImpl(new RepositorioFalso("OK"), null));
        }

        @Test
        @DisplayName("SV-EU-12 · ambos argumentos nulos")
        void ambosNulos() {
            assertThrows(NullPointerException.class, () -> new ServicioPacientesImpl(null, null));
        }
    }

    @Nested
    @DisplayName("SV · MC/DC")
    class McDc {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SV-MC-01 a SV-MC-03 · validación DNI nulo/blanco")
        @CsvFileSource(resources = "/cdu24/servicio-baja-mcdc.csv", numLinesToSkip = 1)
        void dniMcdc(String id, String codigoDni, String esperado) {
            RepositorioFalso repositorio = new RepositorioFalso("OK");
            ServicioPacientesImpl servicio = new ServicioPacientesImpl(repositorio);

            if (esperado.equals("INVALIDO")) {
                assertThrows(DatosInvalidosException.class,
                        () -> servicio.darDeBaja(dni(codigoDni)), id);
                assertEquals(0, repositorio.busquedas, id);
            } else {
                assertEquals(PACIENTE, servicio.darDeBaja(dni(codigoDni)), id);
                assertEquals(1, repositorio.busquedas, id);
            }
        }
    }

    @Nested
    @DisplayName("SV · Valores límite")
    class ValoresLimite {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SV límite · identificadores no vacíos se buscan, no se validan por formato")
        @CsvFileSource(resources = "/cdu24/servicio-baja-limites.csv", numLinesToSkip = 1)
        void dniNoVacio(String id, String dni) {
            RepositorioFalso repositorio = new RepositorioFalso("AUSENTE");

            assertThrows(PacienteNoEncontradoException.class,
                    () -> new ServicioPacientesImpl(repositorio).darDeBaja(dni), id);
            assertEquals(1, repositorio.busquedas, id);
        }
    }

    private static String dni(String codigo) {
        return switch (codigo) {
            case "NORMAL" -> DNI;
            case "MINUSCULA_ESPACIOS" -> " 12345678z ";
            case "AUSENTE" -> "87654321X";
            case "RARO" -> "X";
            case "NULL" -> null;
            case "BLANCO" -> "   ";
            default -> throw new IllegalArgumentException(codigo);
        };
    }

    private static final class RepositorioFalso implements PacienteRepositorio {
        private final String modo;
        private int busquedas;
        private int eliminaciones;
        private String ultimoDni;

        private RepositorioFalso(String modo) {
            this.modo = modo;
        }

        @Override
        public void guardar(Paciente paciente) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<Paciente> buscarPorDni(String dni) {
            busquedas++;
            ultimoDni = dni;
            return modo.equals("AUSENTE") ? Optional.empty() : Optional.of(PACIENTE);
        }

        @Override
        public void actualizar(Paciente paciente) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean eliminar(String dni) {
            eliminaciones++;
            ultimoDni = dni;
            return switch (modo) {
                case "OK" -> true;
                case "FALSO" -> false;
                case "ASOCIADOS" ->
                    throw new PacienteConDatosAsociadosException("datos asociados", null);
                case "PERSISTENCIA" -> throw new IllegalStateException("detalle interno");
                default -> throw new IllegalArgumentException(modo);
            };
        }

        @Override
        public int contar() {
            throw new UnsupportedOperationException();
        }
    }
}
