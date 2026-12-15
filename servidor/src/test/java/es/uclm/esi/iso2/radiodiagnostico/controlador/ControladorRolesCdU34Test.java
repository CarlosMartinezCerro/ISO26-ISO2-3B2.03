package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import es.uclm.esi.iso2.radiodiagnostico.rol.ConfiguracionRolConflictoException;
import es.uclm.esi.iso2.radiodiagnostico.rol.DatosPermisosRol;
import es.uclm.esi.iso2.radiodiagnostico.rol.DatosRolInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.rol.ResultadoRoles;
import es.uclm.esi.iso2.radiodiagnostico.rol.RolNoEncontradoException;
import es.uclm.esi.iso2.radiodiagnostico.rol.RolPermisos;
import es.uclm.esi.iso2.radiodiagnostico.rol.ServicioRoles;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU34, unidad CR ({@link ControladorRoles}), con el servicio simulado (Mockito).
 * Operación × respuesta del servicio: producto cartesiano (15 casos). Diseño: docs/testing/CdU34-diseno-pruebas.md.
 */
@DisplayName("CdU34 · ControladorRoles")
class ControladorRolesCdU34Test {

    private static final RolPermisos MEDICO = new RolPermisos("MEDICO", "Médico", List.of("CONSULTAR_CITAS"));
    private static final DatosPermisosRol DATOS = new DatosPermisosRol(List.of("CONSULTAR_CITAS"));

    private final ServicioRoles servicio = mock(ServicioRoles.class);
    private final ControladorRoles controlador = new ControladorRoles(servicio);

    @Nested
    @DisplayName("CR · Each use (operación × respuesta del servicio)")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CR-EU-01 a CR-EU-15")
        @CsvSource({
                "CR-EU-01, CONSULTAR, OK, 200", "CR-EU-02, CONSULTAR, DI, 400", "CR-EU-03, CONSULTAR, NE, 404",
                "CR-EU-04, CONSULTAR, CF, 409", "CR-EU-05, CONSULTAR, ISE, 500",
                "CR-EU-06, CONFIGURAR, OK, 200", "CR-EU-07, CONFIGURAR, DI, 400", "CR-EU-08, CONFIGURAR, NE, 404",
                "CR-EU-09, CONFIGURAR, CF, 409", "CR-EU-10, CONFIGURAR, ISE, 500",
                "CR-EU-11, RESTABLECER, OK, 200", "CR-EU-12, RESTABLECER, DI, 400",
                "CR-EU-13, RESTABLECER, NE, 404", "CR-EU-14, RESTABLECER, CF, 409",
                "CR-EU-15, RESTABLECER, ISE, 500"})
        void operacionPorRespuesta(String id, String operacion, String respuesta, int codigo) {
            RuntimeException error = switch (respuesta) {
                case "DI" -> new DatosRolInvalidosException("Datos mal.");
                case "NE" -> new RolNoEncontradoException("No existe el rol JEFE.");
                case "CF" -> new ConfiguracionRolConflictoException("Conflicto.");
                case "ISE" -> new IllegalStateException("Fallo interno con detalles");
                default -> null;
            };
            if (error == null) {
                when(servicio.consultar()).thenReturn(List.of(MEDICO));
                when(servicio.configurar(anyString(), any())).thenReturn(MEDICO);
                when(servicio.restablecer(anyString())).thenReturn(MEDICO);
            } else {
                when(servicio.consultar()).thenThrow(error);
                when(servicio.configurar(anyString(), any())).thenThrow(error);
                when(servicio.restablecer(anyString())).thenThrow(error);
            }

            ControladorRoles.Respuesta r = switch (operacion) {
                case "CONSULTAR" -> controlador.consultar();
                case "CONFIGURAR" -> controlador.configurar("MEDICO", DATOS);
                default -> controlador.restablecer("MEDICO");
            };

            assertEquals(codigo, r.codigo(), id);
            ResultadoRoles resultado = r.resultado();
            assertEquals(error == null, resultado.correcto(), id);
            if (error == null) {
                String mensaje = switch (operacion) {
                    case "CONSULTAR" -> "Hay 1 rol(es) configurados.";
                    case "CONFIGURAR" -> "Permisos del rol Médico guardados: 1 permiso(s).";
                    default -> "Permisos del rol Médico restablecidos: 1 permiso(s).";
                };
                assertEquals(mensaje, resultado.mensaje(), id);
                assertEquals(List.of(MEDICO), resultado.roles(), id);
                assertEquals(17, resultado.permisos().size(), id);
            } else {
                String mensaje = respuesta.equals("ISE") ? ControladorRoles.ERROR_INTERNO : error.getMessage();
                assertEquals(mensaje, resultado.mensaje(), id);
                assertTrue(resultado.roles().isEmpty(), id);
                assertTrue(resultado.permisos().isEmpty(), id);
            }
        }

        @Test
        @DisplayName("CR-EU-16: sin cuerpo da 400 y no llama al servicio")
        void configurarSinDatos() {
            ControladorRoles.Respuesta r = controlador.configurar("MEDICO", null);

            assertEquals(400, r.codigo());
            assertEquals(ControladorRoles.FALTAN_DATOS, r.resultado().mensaje());
            assertFalse(r.resultado().correcto());
            verify(servicio, never()).configurar(anyString(), any());
        }

        @Test
        @DisplayName("CR-EU-17: pasa al servicio el rol y la lista tal cual")
        void configurarPasaLosDatos() {
            when(servicio.configurar(anyString(), any())).thenReturn(MEDICO);

            controlador.configurar(" medico ", DATOS);

            verify(servicio).configurar(" medico ", List.of("CONSULTAR_CITAS"));
        }

        @Test
        @DisplayName("CR-EU-18: sin servicio no se puede crear el controlador")
        void constructorSinServicio() {
            assertThrows(NullPointerException.class, () -> new ControladorRoles(null));
        }
    }
}
