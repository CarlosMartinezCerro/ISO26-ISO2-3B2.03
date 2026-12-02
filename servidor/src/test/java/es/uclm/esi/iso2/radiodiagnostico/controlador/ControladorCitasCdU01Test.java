package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioCitas;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU01 · ControladorCitas")
class ControladorCitasCdU01Test {

    @Nested
    @DisplayName("Each use")
    class EachUse {
        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu01/cp-each-use.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("CP-EU · delega la consulta")
        void consultaYDevuelveResultado(String id, String dni, String idCita) {
            ServicioCitas servicio = mock(ServicioCitas.class);
            String dniEsperado = "NULO".equals(dni) ? null
                    : "VACIO".equals(dni) ? ""
                    : "ESPACIOS".equals(dni) ? "   " : dni;
            Cita cita = new Cita("CITA-1", "SOL-1", "12345678Z", "Radiografía",
                    LocalDateTime.of(2026, 12, 1, 10, 0), "SALA-1", EstadoCita.ASIGNADA);
            List<Cita> citas = idCita == null || idCita.isBlank() ? List.of() : List.of(cita);
            when(servicio.buscarCitasPorPaciente(dniEsperado)).thenReturn(citas);

            assertSame(citas, new ControladorCitas(servicio).consultarCitas(dniEsperado));
            verify(servicio).buscarCitasPorPaciente(dniEsperado);
        }
    }

    @Nested
    @DisplayName("Conjetura de errores")
    class ErrorGuessing {
        @Test
        @DisplayName("CP-CJ-01 · propaga el error del servicio")
        void propagaErrorDelServicio() {
            ServicioCitas servicio = mock(ServicioCitas.class);
            IllegalStateException error = new IllegalStateException("fallo de consulta");
            when(servicio.buscarCitasPorPaciente("12345678Z")).thenThrow(error);

            assertSame(error, assertThrows(IllegalStateException.class,
                    () -> new ControladorCitas(servicio).consultarCitas("12345678Z")));
        }
    }

    @Nested
    @DisplayName("Constructor")
    class Constructor {
        @Test
        @DisplayName("PC-EU-01 · acepta un servicio")
        void aceptaServicio() {
            ServicioCitas servicio = mock(ServicioCitas.class);
            new ControladorCitas(servicio);
        }

        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu01/pc-error-guessing.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("PC-CJ-01 · rechaza servicio nulo")
        void rechazaServicioNulo(String id, String token) {
            assertThrows(NullPointerException.class, () -> new ControladorCitas(null));
        }
    }
}
