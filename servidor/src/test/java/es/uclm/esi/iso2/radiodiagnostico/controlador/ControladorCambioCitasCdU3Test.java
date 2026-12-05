package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.cita.CambioNoSolicitableException;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosCambioCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosCambioInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoSolicitudCambio;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoCambioCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioCambioCitas;
import es.uclm.esi.iso2.radiodiagnostico.cita.SolicitudCambioCita;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU3 · ControladorCambioCitas")
class ControladorCambioCitasCdU3Test {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 2, 12, 0);
    private static final DatosCambioCita DATOS =
            new DatosCambioCita("12345678Z", AHORA.plusHours(3), "Motivo");
    private static final SolicitudCambioCita SOLICITUD = new SolicitudCambioCita(
            "CAMBIO-1", "CITA-1", "12345678Z", AHORA.plusHours(1), AHORA.plusHours(3),
            "Motivo", EstadoSolicitudCambio.PENDIENTE, AHORA);

    @Nested
    @DisplayName("CP · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CP-EU · Traducción de resultados del servicio")
        @CsvFileSource(resources = "/cdu3/controlador-each.csv", delimiter = '|', numLinesToSkip = 1)
        void solicitarCambioEachUse(String id, String datosCode, String comportamiento,
                                    String esperado) {
            DatosCambioCita datos = datosCode.equals("NULOS") ? null : DATOS;
            comprobar(id, "CITA-1", datos, comportamiento, esperado);
        }
    }

    @Nested
    @DisplayName("CP · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CP-PW-01 a CP-PW-09")
        @CsvFileSource(resources = "/cdu3/controlador-pairwise.csv", delimiter = '|', numLinesToSkip = 1)
        void solicitarCambioPairwise(String id, String idCita, String datosCode,
                                     String comportamiento, String esperado) {
            DatosCambioCita datos = switch (datosCode) {
                case "VALIDOS" -> DATOS;
                case "NULOS" -> null;
                case "INVALIDOS" -> new DatosCambioCita(null, DATOS.fechaHoraPropuesta(), "Motivo");
                default -> throw new IllegalArgumentException(datosCode);
            };
            comprobar(id, idCita.equals("BLANCO") ? " " : "CITA-1",
                    datos, comportamiento, esperado);
        }
    }

    @Nested
    @DisplayName("CP · Constructor")
    class Constructor {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CP-CN-01: servicio obligatorio")
        @CsvFileSource(resources = "/cdu3/controlador-constructor.csv", delimiter = '|', numLinesToSkip = 1)
        void servicioObligatorio(String id) {
            assertThrows(NullPointerException.class, () -> new ControladorCambioCitas(null), id);
        }
    }

    private static void comprobar(String id, String idCita, DatosCambioCita datos,
                                  String comportamiento, String esperado) {
        ServicioFalso servicio = new ServicioFalso(comportamiento);
        ControladorCambioCitas controlador = new ControladorCambioCitas(servicio);

        switch (esperado) {
            case "OK" -> assertEquals(new ResultadoCambioCita(true,
                    "La solicitud de cambio queda pendiente de aprobación.", "CAMBIO-1"),
                    controlador.solicitarCambio(idCita, datos), id);
            case "DOMINIO" -> {
                ResultadoCambioCita resultado = controlador.solicitarCambio(idCita, datos);
                assertEquals(false, resultado.correcto(), id);
                assertEquals(servicio.mensajeDominio, resultado.mensaje(), id);
                assertNull(resultado.idSolicitudCambio(), id);
            }
            case "ISE" -> assertEquals(new ResultadoCambioCita(false,
                    "No se pudo procesar la solicitud de cambio.", null),
                    controlador.solicitarCambio(idCita, datos), id);
            case "LOCAL" -> {
                ResultadoCambioCita resultado = controlador.solicitarCambio(idCita, datos);
                assertEquals(new ResultadoCambioCita(false,
                        "Los datos del cambio son obligatorios.", null), resultado, id);
            }
            case "THROWN" -> assertThrows(IllegalArgumentException.class,
                    () -> controlador.solicitarCambio(idCita, datos), id);
            default -> throw new IllegalArgumentException(esperado);
        }

        if (datos == null) {
            assertEquals(0, servicio.llamadas, id + ": no debe delegar datos nulos");
        } else {
            assertEquals(1, servicio.llamadas, id);
            assertEquals(idCita, servicio.idRecibido, id);
            assertEquals(datos, servicio.datosRecibidos, id);
        }
    }

    private static final class ServicioFalso implements ServicioCambioCitas {
        private final String comportamiento;
        private final String mensajeDominio = "rechazo funcional";
        private int llamadas;
        private String idRecibido;
        private DatosCambioCita datosRecibidos;

        ServicioFalso(String comportamiento) {
            this.comportamiento = comportamiento;
        }

        @Override
        public SolicitudCambioCita solicitarCambio(String idCita, String dniPaciente,
                                                   DatosCambioCita datos) {
            llamadas++;
            idRecibido = idCita;
            datosRecibidos = datos;
            return switch (comportamiento) {
                case "OK" -> SOLICITUD;
                case "DATOS" -> throw new DatosCambioInvalidosException(mensajeDominio);
                case "CITA" -> throw new CitaNoEncontradaException(mensajeDominio);
                case "NO_SOLICITABLE" -> throw new CambioNoSolicitableException(mensajeDominio);
                case "ISE" -> throw new IllegalStateException("detalle interno");
                case "UNEXPECTED" -> throw new IllegalArgumentException("fallo no previsto");
                default -> throw new IllegalArgumentException(comportamiento);
            };
        }
    }
}
