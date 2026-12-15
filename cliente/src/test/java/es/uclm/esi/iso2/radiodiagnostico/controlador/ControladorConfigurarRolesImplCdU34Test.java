package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.rol.ClienteRoles;
import es.uclm.esi.iso2.radiodiagnostico.rol.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.rol.PermisoDisponible;
import es.uclm.esi.iso2.radiodiagnostico.rol.ResultadoRoles;
import es.uclm.esi.iso2.radiodiagnostico.rol.RolPermisos;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaConfigurarRoles;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU34, unidades CC ({@code cargar}), CS ({@code seleccionarRol}), CG ({@code guardar}) y CE
 * ({@code restablecer}) de {@link ControladorConfigurarRolesImpl}, con vista y cliente falsos.
 * Diseño: docs/testing/CdU34-diseno-pruebas.md.
 */
@DisplayName("CdU34 · ControladorConfigurarRolesImpl")
class ControladorConfigurarRolesImplCdU34Test {

    private static final List<PermisoDisponible> CATALOGO = List.of(
            new PermisoDisponible("CONSULTAR_CITAS", "Consultar sus citas"),
            new PermisoDisponible("SOLICITAR_PRUEBAS", "Solicitar pruebas"));
    private static final RolPermisos PACIENTE = new RolPermisos("PACIENTE", "Paciente", List.of("CONSULTAR_CITAS"));
    private static final RolPermisos MEDICO =
            new RolPermisos("MEDICO", "Médico", List.of("CONSULTAR_CITAS", "SOLICITAR_PRUEBAS"));
    private static final RolPermisos MEDICO_GUARDADO = new RolPermisos("MEDICO", "Médico", List.of("SOLICITAR_PRUEBAS"));
    private static final ResultadoRoles CARGA =
            new ResultadoRoles(true, "Hay 2 rol(es) configurados.", List.of(PACIENTE, MEDICO), CATALOGO);

    private final VistaFalsa vista = new VistaFalsa();
    private final ClienteFalso cliente = new ClienteFalso();
    private final ControladorConfigurarRolesImpl controlador = new ControladorConfigurarRolesImpl(vista, cliente);

    @Nested
    @DisplayName("CC, CS, CG y CE · Each use")
    class EachUse {

        @Test
        @DisplayName("CC-EU-01: cargar muestra los roles y el catálogo")
        void cargarCorrecto() {
            cliente.respuesta = "K1";

            controlador.cargar();

            assertEquals(List.of(List.of(PACIENTE, MEDICO)), vista.rolesMostrados);
            assertEquals(List.of(CATALOGO), vista.catalogos);
            assertEquals(List.of(), vista.errores);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CC-EU-02 a CC-EU-04: cargar sin éxito")
        @CsvSource({"CC-EU-02, K2, No se pudo.", "CC-EU-03, K3, " + ControladorConfigurarRolesImpl.MENSAJE_SIN_CONEXION,
                "CC-EU-04, K4, " + ControladorConfigurarRolesImpl.MENSAJE_SIN_CONEXION})
        void cargarSinExito(String id, String respuesta, String mensaje) {
            cliente.respuesta = respuesta;

            controlador.cargar();

            assertEquals(List.of(mensaje), vista.errores, id);
            assertTrue(vista.rolesMostrados.isEmpty(), id);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CS-EU-01 a CS-EU-04: seleccionarRol marca sus permisos y nunca muestra errores")
        @CsvSource(delimiter = '|', value = {
                "CS-EU-01 | C1 | MEDICO | CONSULTAR_CITAS SOLICITAR_PRUEBAS",
                "CS-EU-02 | C1 | | ",
                "CS-EU-03 | C1 | JEFE | ",
                "CS-EU-04 | C2 | MEDICO | "})
        void seleccionarRol(String id, String carga, String rol, String marcados) {
            cargarSi(carga);
            vista.rol = rol;

            controlador.seleccionarRol();

            assertEquals(List.of(marcados == null ? List.of() : List.of(marcados.split(" "))), vista.marcados, id);
            assertEquals(List.of(), vista.errores, id);
        }

        @Test
        @DisplayName("CG-EU-01: guardar envía los permisos marcados y marca lo que ha guardado el servidor")
        void guardarCorrecto() {
            cargarSi("C1");
            vista.rol = "MEDICO";
            vista.permisosMarcados = List.of("SOLICITAR_PRUEBAS");
            cliente.respuesta = "K1";

            controlador.guardar();

            assertEquals(List.of("MEDICO=[SOLICITAR_PRUEBAS]"), cliente.llamadas);
            assertEquals(List.of(MEDICO_GUARDADO.permisos()), vista.marcados);
            assertEquals(List.of("Permisos guardados."), vista.exitos);
        }

        @Test
        @DisplayName("CG-EU-02: tras guardar, volver a elegir el rol marca lo guardado (no lo cargado al principio)")
        void guardarActualizaLoCargado() {
            cargarSi("C1");
            vista.rol = "MEDICO";
            vista.permisosMarcados = List.of("SOLICITAR_PRUEBAS");
            cliente.respuesta = "K1";
            controlador.guardar();
            vista.marcados.clear();

            controlador.seleccionarRol();

            assertEquals(List.of(MEDICO_GUARDADO.permisos()), vista.marcados);
        }

        @Test
        @DisplayName("CG-EU-03: si el servidor rechaza, se muestra su mensaje y no cambia lo cargado")
        void guardarRechazado() {
            cargarSi("C1");
            vista.rol = "MEDICO";
            vista.permisosMarcados = List.of();
            cliente.respuesta = "K2";

            controlador.guardar();
            controlador.seleccionarRol();

            assertEquals(List.of("No se pudo."), vista.errores);
            assertEquals(List.of(MEDICO.permisos()), vista.marcados);
        }

        @Test
        @DisplayName("CE-EU-01: restablecer pide al servidor los permisos por defecto del rol y los marca")
        void restablecerCorrecto() {
            cargarSi("C1");
            vista.rol = "MEDICO";
            cliente.respuesta = "K1";

            controlador.restablecer();

            assertEquals(List.of("MEDICO=por defecto"), cliente.llamadas);
            assertEquals(List.of(MEDICO_GUARDADO.permisos()), vista.marcados);
            assertEquals(List.of("Permisos guardados."), vista.exitos);
        }

        @Test
        @DisplayName("CK-EU-01: sin vista o sin cliente no se puede crear el controlador")
        void constructores() {
            assertThrows(NullPointerException.class, () -> new ControladorConfigurarRolesImpl(null, cliente));
            assertThrows(NullPointerException.class, () -> new ControladorConfigurarRolesImpl(vista, null));
        }
    }

    @Nested
    @DisplayName("CG y CE · Pairwise (carga × rol × respuesta)")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CG-PW-01 a CG-PW-12: 12 casos cubren los 26 pares (PICT, CdU34-CG), con guardar y restablecer")
        @CsvFileSource(resources = "/cdu34/cg-pairwise.csv", delimiter = '|', numLinesToSkip = 1)
        void guardarYRestablecer(String id, String carga, String rol, String respuesta, String esperado) {
            for (String operacion : List.of("guardar", "restablecer")) {
                VistaFalsa v = new VistaFalsa();
                ClienteFalso c = new ClienteFalso();
                ControladorConfigurarRolesImpl ctrl = new ControladorConfigurarRolesImpl(v, c);
                if (carga.equals("C1")) {
                    c.respuesta = "K1";
                    ctrl.cargar();
                    c.llamadas.clear();
                }
                v.rol = switch (rol) {
                    case "S1" -> "MEDICO";
                    case "S2" -> null;
                    default -> "JEFE";
                };
                v.permisosMarcados = List.of("SOLICITAR_PRUEBAS");
                c.respuesta = respuesta;

                if (operacion.equals("guardar")) {
                    ctrl.guardar();
                } else {
                    ctrl.restablecer();
                }

                String caso = id + " (" + operacion + ")";
                switch (esperado) {
                    case "EXITO" -> {
                        assertEquals(List.of("Permisos guardados."), v.exitos, caso);
                        assertEquals(List.of(), v.errores, caso);
                    }
                    case "SIN_ROLES" -> {
                        assertEquals(List.of(ControladorConfigurarRolesImpl.MENSAJE_SIN_ROLES), v.errores, caso);
                        assertEquals(List.of(), c.llamadas, caso);
                    }
                    case "SIN_ROL" -> {
                        assertEquals(List.of(ControladorConfigurarRolesImpl.MENSAJE_SIN_ROL), v.errores, caso);
                        assertEquals(List.of(), c.llamadas, caso);
                    }
                    default -> assertEquals(List.of(ControladorConfigurarRolesImpl.MENSAJE_SIN_CONEXION),
                            v.errores, caso);
                }
            }
        }
    }

    @Nested
    @DisplayName("Cobertura de decisiones")
    class Decisiones {

        @Test
        @DisplayName("CD-01: respuesta correcta sin roles (no hay nada que marcar, pero se avisa del éxito)")
        void exitoSinRoles() {
            cargarSi("C1");
            vista.rol = "MEDICO";
            cliente.respuesta = "VACIA";

            controlador.guardar();

            assertEquals(List.of(), vista.marcados);
            assertEquals(List.of("Permisos guardados."), vista.exitos);
        }

        @Test
        @DisplayName("CD-02: volver a cargar sustituye los roles anteriores")
        void cargarDosVeces() {
            cargarSi("C1");
            cliente.respuesta = "SOLO_PACIENTE";
            controlador.cargar();
            vista.rol = "MEDICO";

            controlador.guardar();

            assertEquals(List.of(ControladorConfigurarRolesImpl.MENSAJE_SIN_ROL), vista.errores);
        }
    }

    private void cargarSi(String carga) {
        if (carga.equals("C1")) {
            cliente.respuesta = "K1";
            controlador.cargar();
            cliente.llamadas.clear();
        }
    }

    /** Vista falsa: apunta lo que le pide el controlador. */
    private static final class VistaFalsa implements VistaConfigurarRoles {
        String rol;
        List<String> permisosMarcados = List.of();
        final List<List<RolPermisos>> rolesMostrados = new ArrayList<>();
        final List<List<PermisoDisponible>> catalogos = new ArrayList<>();
        final List<List<String>> marcados = new ArrayList<>();
        final List<String> exitos = new ArrayList<>();
        final List<String> errores = new ArrayList<>();

        @Override
        public void mostrarRoles(List<RolPermisos> roles, List<PermisoDisponible> permisos) {
            rolesMostrados.add(roles);
            catalogos.add(permisos);
        }

        @Override
        public String obtenerRolSeleccionado() {
            return rol;
        }

        @Override
        public void marcarPermisos(List<String> permisos) {
            marcados.add(permisos);
        }

        @Override
        public List<String> obtenerPermisosMarcados() {
            return permisosMarcados;
        }

        @Override
        public void mostrarExito(String mensaje) {
            exitos.add(mensaje);
        }

        @Override
        public void mostrarError(String mensaje) {
            errores.add(mensaje);
        }
    }

    /**
     * Cliente falso. Respuestas: K1 correcta, K2 rechazada por el servidor, K3 null, K4 sin conexión,
     * VACIA correcta sin roles y SOLO_PACIENTE (al cargar) solo con el rol paciente.
     */
    private static final class ClienteFalso implements ClienteRoles {
        String respuesta = "K1";
        final List<String> llamadas = new ArrayList<>();

        @Override
        public ResultadoRoles consultar() {
            llamadas.add("consultar");
            if (respuesta.equals("SOLO_PACIENTE")) {
                return new ResultadoRoles(true, "Hay 1 rol(es) configurados.", List.of(PACIENTE), CATALOGO);
            }
            return responder(CARGA);
        }

        @Override
        public ResultadoRoles configurar(String rol, List<String> permisos) {
            llamadas.add(rol + "=" + permisos);
            return responder(new ResultadoRoles(true, "Permisos guardados.", List.of(MEDICO_GUARDADO), CATALOGO));
        }

        @Override
        public ResultadoRoles restablecer(String rol) {
            llamadas.add(rol + "=por defecto");
            return responder(new ResultadoRoles(true, "Permisos guardados.", List.of(MEDICO_GUARDADO), CATALOGO));
        }

        private ResultadoRoles responder(ResultadoRoles correcta) {
            return switch (respuesta) {
                case "K1" -> correcta;
                case "K2" -> new ResultadoRoles(false, "No se pudo.", List.of(), List.of());
                case "K3" -> null;
                case "K4" -> throw new ErrorComunicacionException("Sin red", null);
                case "VACIA" -> new ResultadoRoles(true, "Permisos guardados.", List.of(), CATALOGO);
                default -> throw new IllegalStateException(respuesta);
            };
        }
    }
}
