package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.notificacion.CanalNotificacion;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.DatosNotificacion;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.Notificacion;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.NotificacionInvalidaException;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.PacienteNoEncontradoException;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.PasarelaNoDisponibleException;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.RespuestaListadoNotificaciones;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.ResultadoNotificacion;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.ServicioNotificaciones;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.TipoNotificacion;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU5, unidades CN ({@code notificar}), CH ({@code historialPaciente}) y CK (constructor) de
 * {@link ControladorNotificaciones}. El servicio es un doble que responde según V.
 * Diseño: docs/testing/CdU5-diseno-pruebas.md.
 */
@DisplayName("CdU5 · ControladorNotificaciones")
class ControladorNotificacionesCdU5Test {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 2, 10, 30);
    private static final DatosNotificacion DATOS =
            new DatosNotificacion("12345678Z", CanalNotificacion.SMS, "Asunto", "Mensaje");
    private static final Notificacion SMS = new Notificacion("NOT-007", "12345678Z", TipoNotificacion.GENERAL,
            CanalNotificacion.SMS, "600111222", "Asunto", "Mensaje", FECHA);
    private static final Notificacion APP = new Notificacion("NOT-008", "12345678Z", TipoNotificacion.GENERAL,
            CanalNotificacion.APLICACION, "12345678Z", "Asunto", "Mensaje", FECHA);

    @Nested
    @DisplayName("CN · Each use: notificar")
    class Notificar {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CN-EU-01 a CN-EU-06")
        @CsvSource(delimiter = '|', value = {
                "CN-EU-01 = CN-DC-01 | V1 | true  | Notificación NOT-007 enviada por SMS al 600111222. | NOT-007",
                "CN-EU-02 = CN-DC-02 | V2 | true  | Notificación NOT-008 enviada a la aplicación del paciente 12345678Z. | NOT-008",
                "CN-EU-03 | V3 | false | El campo asunto es obligatorio. | ''",
                "CN-EU-04 | V4 | false | No existe ningún paciente con el DNI 99999999R. | ''",
                "CN-EU-05 | V5 | false | " + ControladorNotificaciones.PASARELA_NO_DISPONIBLE + " | ''",
                "CN-EU-06 | V6 | false | " + ControladorNotificaciones.ERROR_INTERNO + " | ''"})
        void notificar(String id, String v, boolean correcto, String mensaje, String idNotificacion) {
            ServicioFalso servicio = new ServicioFalso(v);
            ResultadoNotificacion resultado = new ControladorNotificaciones(servicio).notificar(DATOS);
            assertEquals(new ResultadoNotificacion(correcto, mensaje, idNotificacion.isEmpty() ? null : idNotificacion),
                    resultado, id);
            assertSame(DATOS, servicio.datosRecibidos, id + ": pasa los datos tal cual");
            assertEquals(TipoNotificacion.GENERAL, servicio.tipoRecibido, id + ": el CdU5 notifica avisos generales");
        }

        @Test
        @DisplayName("CN-EU-07: un fallo no previsto se propaga (RutasNotificaciones responde 500)")
        void falloNoPrevisto() {
            ControladorNotificaciones controlador = new ControladorNotificaciones(new ServicioFalso("V7"));
            assertThrows(IllegalArgumentException.class, () -> controlador.notificar(DATOS));
        }
    }

    @Nested
    @DisplayName("CH · Each use: historial")
    class Historial {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CH-EU-01 a CH-EU-04")
        @CsvSource(delimiter = '|', value = {
                "CH-EU-01 | V1 | true  | 2 notificación(es) encontradas. | 2",
                "CH-EU-02 | V8 | true  | 0 notificación(es) encontradas. | 0",
                "CH-EU-03 | V3 | false | El campo dni es obligatorio. | 0",
                "CH-EU-04 | V6 | false | " + ControladorNotificaciones.ERROR_INTERNO + " | 0"})
        void historial(String id, String v, boolean correcto, String mensaje, int numero) {
            ServicioFalso servicio = new ServicioFalso(v);
            RespuestaListadoNotificaciones respuesta = new ControladorNotificaciones(servicio).historialPaciente("12345678Z");
            assertEquals(correcto, respuesta.correcto(), id);
            assertEquals(mensaje, respuesta.mensaje(), id);
            assertEquals(numero, respuesta.notificaciones().size(), id);
            if (numero == 2) {
                assertEquals(List.of(APP, SMS), respuesta.notificaciones(), id + ": mismo orden que el servicio");
            }
            assertEquals("12345678Z", servicio.dniRecibido, id);
        }

        @Test
        @DisplayName("CH-EU-05: un fallo no previsto se propaga")
        void falloNoPrevisto() {
            ControladorNotificaciones controlador = new ControladorNotificaciones(new ServicioFalso("V7"));
            assertThrows(IllegalArgumentException.class, () -> controlador.historialPaciente("12345678Z"));
        }
    }

    @Test
    @DisplayName("CK-EU-01: el servicio es obligatorio")
    void servicioObligatorio() {
        NullPointerException error = assertThrows(NullPointerException.class, () -> new ControladorNotificaciones(null));
        assertTrue(error.getMessage().contains("servicio"));
    }

    /**
     * V1 notifica por SMS (o historial con dos); V2 por la aplicación; V3 datos inválidos; V4 paciente inexistente;
     * V5 pasarela caída; V6 fallo de la base de datos; V7 fallo no previsto; V8 historial vacío.
     */
    private static final class ServicioFalso implements ServicioNotificaciones {
        private final String v;
        DatosNotificacion datosRecibidos;
        TipoNotificacion tipoRecibido;
        String dniRecibido;

        ServicioFalso(String v) {
            this.v = v;
        }

        @Override
        public Notificacion notificar(DatosNotificacion datos, TipoNotificacion tipo) {
            datosRecibidos = datos;
            tipoRecibido = tipo;
            return switch (v) {
                case "V1" -> SMS;
                case "V2" -> APP;
                default -> {
                    lanzar("asunto");
                    yield null;
                }
            };
        }

        @Override
        public List<Notificacion> historialPaciente(String dniPaciente) {
            dniRecibido = dniPaciente;
            return switch (v) {
                case "V1" -> List.of(APP, SMS);
                case "V8" -> List.of();
                default -> {
                    lanzar("dni");
                    yield null;
                }
            };
        }

        private void lanzar(String campo) {
            switch (v) {
                case "V3" -> throw new NotificacionInvalidaException("El campo " + campo + " es obligatorio.");
                case "V4" -> throw new PacienteNoEncontradoException("No existe ningún paciente con el DNI 99999999R.");
                case "V5" -> throw new PasarelaNoDisponibleException("Operador caído");
                case "V6" -> throw new IllegalStateException("MySQL caído");
                default -> throw new IllegalArgumentException("fallo no previsto");
            }
        }
    }
}
