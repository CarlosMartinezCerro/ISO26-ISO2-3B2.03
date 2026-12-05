package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.informe.HistorialClinicoNoDisponibleException;
import es.uclm.esi.iso2.radiodiagnostico.informe.InformeNoEncontradoException;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.CanalNotificacion;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.Notificacion;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.NotificacionInvalidaException;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.PacienteNoEncontradoException;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.PasarelaNoDisponibleException;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.ResultadoNotificacion;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.ServicioNotificacionInforme;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.TipoNotificacion;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU7, unidades CI ({@code notificarInforme}) y CK (constructor) de {@link ControladorNotificacionInforme}.
 * El servicio es un doble que responde según V. Diseño: docs/testing/CdU7-diseno-pruebas.md.
 */
@DisplayName("CdU7 · ControladorNotificacionInforme")
class ControladorNotificacionInformeCdU7Test {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 3, 9, 0);

    @Nested
    @DisplayName("CI · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CI-EU-01 a CI-EU-08")
        @CsvSource(delimiter = '|', value = {
                "CI-EU-01 = CI-DC-01 | V1 | true | Se ha avisado al paciente 12345678Z del informe 7 por SMS al 600111222 (NOT-003). | NOT-003",
                "CI-EU-02 = CI-DC-02 | V2 | true | Se ha avisado al paciente 12345678Z del informe 7 en su aplicación (NOT-004). | NOT-004",
                "CI-EU-03 | V3 | false | El campo canal es obligatorio. | ''",
                "CI-EU-04 | V4 | false | No existe ningún paciente con el DNI 12345678Z. | ''",
                "CI-EU-05 | V5 | false | No existe o no es valido el informe con id 7. | ''",
                "CI-EU-06 | V6 | false | " + ControladorNotificacionInforme.PASARELA_NO_DISPONIBLE + " | ''",
                "CI-EU-07 | V7 | false | " + ControladorNotificacionInforme.HISTORIAL_NO_DISPONIBLE + " | ''",
                "CI-EU-08 | V8 | false | " + ControladorNotificacionInforme.ERROR_INTERNO + " | ''"})
        void notificar(String id, String v, boolean correcto, String mensaje, String idNotificacion) {
            ServicioFalso servicio = new ServicioFalso(v);
            CanalNotificacion canal = "V2".equals(v) ? CanalNotificacion.APLICACION : CanalNotificacion.SMS;
            ResultadoNotificacion resultado = new ControladorNotificacionInforme(servicio).notificarInforme(7, canal);
            assertEquals(new ResultadoNotificacion(correcto, mensaje,
                    idNotificacion.isEmpty() ? null : idNotificacion), resultado, id);
            assertEquals(7L, servicio.idRecibido, id + ": pasa el informe tal cual");
            assertEquals(canal, servicio.canalRecibido, id + ": pasa el canal tal cual");
        }

        @Test
        @DisplayName("CI-EU-09: un fallo no previsto se propaga (Javalin responde 500)")
        void falloNoPrevisto() {
            ControladorNotificacionInforme controlador = new ControladorNotificacionInforme(new ServicioFalso("V9"));
            assertThrows(IllegalArgumentException.class, () -> controlador.notificarInforme(7, CanalNotificacion.SMS));
        }
    }

    @Test
    @DisplayName("CK-EU-01: sin servicio")
    void sinServicio() {
        assertThrows(NullPointerException.class, () -> new ControladorNotificacionInforme(null));
    }

    /** Servicio falso: V1 SMS, V2 aplicación, V3..V9 cada error. */
    static final class ServicioFalso implements ServicioNotificacionInforme {
        private final String v;
        long idRecibido;
        CanalNotificacion canalRecibido;

        ServicioFalso(String v) {
            this.v = v;
        }

        @Override
        public Notificacion notificarInforme(long idInforme, CanalNotificacion canal) {
            idRecibido = idInforme;
            canalRecibido = canal;
            return switch (v) {
                case "V1" -> new Notificacion("NOT-003", "12345678Z", TipoNotificacion.INFORME,
                        CanalNotificacion.SMS, "600111222", "Informe disponible", "M", FECHA);
                case "V2" -> new Notificacion("NOT-004", "12345678Z", TipoNotificacion.INFORME,
                        CanalNotificacion.APLICACION, "12345678Z", "Informe disponible", "M", FECHA);
                case "V3" -> throw new NotificacionInvalidaException("El campo canal es obligatorio.");
                case "V4" -> throw new PacienteNoEncontradoException("No existe ningún paciente con el DNI 12345678Z.");
                case "V5" -> throw new InformeNoEncontradoException(idInforme);
                case "V6" -> throw new PasarelaNoDisponibleException("caída");
                case "V7" -> throw new HistorialClinicoNoDisponibleException("caído");
                case "V8" -> throw new IllegalStateException("BD");
                default -> throw new IllegalArgumentException("no previsto");
            };
        }
    }
}
