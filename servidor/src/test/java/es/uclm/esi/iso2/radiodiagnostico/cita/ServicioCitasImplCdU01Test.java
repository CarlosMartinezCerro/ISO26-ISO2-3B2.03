package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudRepositorio;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU01 · ServicioCitasImpl")
class ServicioCitasImplCdU01Test {

    private static final Cita CITA = new Cita("CITA-1", "SOL-1", "12345678Z",
            "Radiografía", LocalDateTime.of(2026, 12, 1, 10, 0), "SALA-1", EstadoCita.ASIGNADA);

    @Nested
    @DisplayName("Each use")
    class EachUse {
        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu01/sp-each-use.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("SP-EU · delega la búsqueda por DNI")
        void delegaYDevuelveLaLista(String id, String tokenDni, String idEsperado) {
            CitaRepositorio repositorio = mock(CitaRepositorio.class);
            String dni = switch (tokenDni) {
                case "D1" -> "12345678Z";
                case "AUSENTE" -> "99999999R";
                case "NULO" -> null;
                case "VACIO" -> "";
                default -> "   ";
            };
            List<Cita> citas = idEsperado == null || idEsperado.isBlank() ? List.of() : List.of(CITA);
            when(repositorio.buscarPorDniPaciente(dni)).thenReturn(citas);
            ServicioCitasImpl servicio = new ServicioCitasImpl(
                    mock(SolicitudRepositorio.class), repositorio, Clock.systemUTC());

            assertSame(citas, servicio.buscarCitasPorPaciente(dni));
            verify(repositorio).buscarPorDniPaciente(dni);
        }
    }

    @Nested
    @DisplayName("Conjetura de errores")
    class ErrorGuessing {
        @Test
        @DisplayName("SP-CJ-01 · propaga el error del repositorio")
        void propagaErrorDeRepositorio() {
            CitaRepositorio repositorio = mock(CitaRepositorio.class);
            IllegalStateException error = new IllegalStateException("fallo persistencia");
            when(repositorio.buscarPorDniPaciente("12345678Z")).thenThrow(error);
            ServicioCitasImpl servicio = new ServicioCitasImpl(
                    mock(SolicitudRepositorio.class), repositorio, Clock.systemUTC());

            assertSame(error, assertThrows(IllegalStateException.class,
                    () -> servicio.buscarCitasPorPaciente("12345678Z")));
        }
    }

    @Nested
    @DisplayName("Constructor")
    class Constructor {
        @Test
        @DisplayName("SC-EU-01 · los dos constructores aceptan dependencias válidas")
        void constructoresValidos() {
            SolicitudRepositorio solicitudes = mock(SolicitudRepositorio.class);
            CitaRepositorio citas = mock(CitaRepositorio.class);

            new ServicioCitasImpl(solicitudes, citas);
            new ServicioCitasImpl(solicitudes, citas, Clock.systemUTC());
        }

        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu01/sc-error-guessing.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("SC-CJ · rechaza dependencias nulas")
        void rechazaDependenciaNula(String id, String dependenciaNula) {
            SolicitudRepositorio solicitudes = mock(SolicitudRepositorio.class);
            CitaRepositorio citas = mock(CitaRepositorio.class);
            Clock reloj = Clock.systemUTC();

            assertThrows(NullPointerException.class, () -> {
                switch (dependenciaNula) {
                    case "SOLICITUDES" -> new ServicioCitasImpl(null, citas, reloj);
                    case "CITAS" -> new ServicioCitasImpl(solicitudes, null, reloj);
                    default -> new ServicioCitasImpl(solicitudes, citas, null);
                }
            });
        }
    }
}
