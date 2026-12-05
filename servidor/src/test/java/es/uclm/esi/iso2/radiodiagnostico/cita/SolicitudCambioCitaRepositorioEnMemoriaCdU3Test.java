package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU3 · SolicitudCambioCitaRepositorioEnMemoria")
class SolicitudCambioCitaRepositorioEnMemoriaCdU3Test {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 2, 12, 0);

    @Nested
    @DisplayName("MG y MB · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("MG/MB-EU · Guardar y buscar por cita")
        @CsvFileSource(resources = "/cdu3/repositorio-memoria.csv", delimiter = '|', numLinesToSkip = 1)
        void guardarYBuscar(String id, String escenario) {
            SolicitudCambioCitaRepositorioEnMemoria repositorio =
                    new SolicitudCambioCitaRepositorioEnMemoria();
            SolicitudCambioCita solicitud = solicitud("CAMBIO-1", "CITA-1");

            switch (escenario) {
                case "SAVE_AND_FIND" -> {
                    repositorio.guardar(solicitud);
                    assertEquals(List.of(solicitud), repositorio.buscarPorCita("CITA-1"), id);
                }
                case "EMPTY" -> assertEquals(List.of(),
                        repositorio.buscarPorCita("CITA-INEXISTENTE"), id);
                case "MULTIPLE" -> {
                    SolicitudCambioCita segunda = solicitud("CAMBIO-2", "CITA-1");
                    repositorio.guardar(solicitud);
                    repositorio.guardar(segunda);
                    assertEquals(List.of(solicitud, segunda),
                            repositorio.buscarPorCita("CITA-1"), id);
                }
                case "NULL" -> assertThrows(NullPointerException.class,
                        () -> repositorio.guardar(null), id);
                default -> throw new IllegalArgumentException(escenario);
            }
        }
    }

    private static SolicitudCambioCita solicitud(String id, String idCita) {
        return new SolicitudCambioCita(id, idCita, "12345678Z",
                AHORA.plusHours(1), AHORA.plusHours(3), "Motivo",
                EstadoSolicitudCambio.PENDIENTE, AHORA);
    }
}
