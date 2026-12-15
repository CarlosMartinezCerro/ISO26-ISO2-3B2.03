package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.paciente.DatosAltaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.paciente.DatosInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.paciente.Paciente;
import es.uclm.esi.iso2.radiodiagnostico.paciente.PacienteConDatosAsociadosException;
import es.uclm.esi.iso2.radiodiagnostico.paciente.PacienteNoEncontradoException;
import es.uclm.esi.iso2.radiodiagnostico.paciente.ResultadoBaja;
import es.uclm.esi.iso2.radiodiagnostico.paciente.ServicioPacientes;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU24 · ControladorPacientes")
class ControladorPacientesCdU24Test {

    private static final String DNI = "12345678Z";
    private static final Paciente PACIENTE =
            new Paciente(DNI, "Ana", "Pérez Ruiz", LocalDate.of(1985, 3, 2), "600000000");

    @Nested
    @DisplayName("CS · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CS-EU-01 a CS-EU-05 · traducción del servicio")
        @CsvFileSource(resources = "/cdu24/controlador-servidor-baja.csv", numLinesToSkip = 1)
        void bajaEachUse(String id, String dni, String resultado, boolean correcto, String mensaje) {
            ServicioFalso servicio = new ServicioFalso(resultado);
            ControladorPacientes controlador = new ControladorPacientes(servicio);

            ResultadoBaja respuesta = controlador.darDeBaja(dni);

            assertEquals(correcto, respuesta.correcto(), id);
            assertEquals(mensaje, respuesta.mensaje(), id);
            assertEquals(1, servicio.llamadas, id);
            assertEquals(dni, servicio.ultimoDni, id);
        }

        @Test
        @DisplayName("CS-EU-07 · servicio obligatorio")
        void servicioNulo() {
            assertThrows(NullPointerException.class, () -> new ControladorPacientes(null));
        }
    }

    @Nested
    @DisplayName("CS · Conjetura de errores")
    class ConjeturaErrores {

        @Test
        @DisplayName("CS-EU-06 · servicio nulo devuelve una excepción no prevista por el contrato")
        void servicioDevuelveNulo() {
            ControladorPacientes controlador = new ControladorPacientes(new ServicioFalso("NULO"));

            assertThrows(NullPointerException.class, () -> controlador.darDeBaja(DNI));
        }
    }

    private static final class ServicioFalso implements ServicioPacientes {
        private final String respuesta;
        private int llamadas;
        private String ultimoDni;

        private ServicioFalso(String respuesta) {
            this.respuesta = respuesta;
        }

        @Override
        public Paciente darDeAlta(DatosAltaPaciente datos) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<Paciente> buscarPorDni(String dni) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Paciente darDeBaja(String dni) {
            llamadas++;
            ultimoDni = dni;
            return switch (respuesta) {
                case "OK" -> PACIENTE;
                case "DATOS_INVALIDOS" -> throw new DatosInvalidosException("El campo dni es obligatorio.");
                case "NO_ENCONTRADO" -> throw new PacienteNoEncontradoException(
                        "No existe ningún paciente con el DNI " + dni + ".");
                case "ASOCIADOS" -> throw new PacienteConDatosAsociadosException("datos asociados", null);
                case "PERSISTENCIA" -> throw new IllegalStateException("detalle interno");
                case "NULO" -> null;
                default -> throw new IllegalArgumentException(respuesta);
            };
        }

        @Override
        public int getNumPacientes() {
            throw new UnsupportedOperationException();
        }
    }
}
