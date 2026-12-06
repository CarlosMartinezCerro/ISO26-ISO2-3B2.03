package es.uclm.esi.iso2.radiodiagnostico.rol;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU34, unidades SR ({@code configurar}), SO ({@code consultar}), SE ({@code restablecer}) y ST
 * ({@code tienePermiso}) de {@link ServicioRolesImpl}, con el repositorio en memoria real.
 * Diseño: docs/testing/CdU34-diseno-pruebas.md. Los valores (R1, P2, G1...) son los del apartado 3.
 */
@DisplayName("CdU34 · ServicioRolesImpl")
class ServicioRolesImplCdU34Test {

    private static final String GESTION = "GESTIONAR_ROLES_Y_PERMISOS";

    private RolRepositorioEnMemoria repositorio;
    private ServicioRolesImpl servicio;

    @BeforeEach
    void crearServicio() {
        repositorio = new RolRepositorioEnMemoria();
        servicio = new ServicioRolesImpl(repositorio);
    }

    @Nested
    @DisplayName("SR, SO, SE y ST · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SR-EU-01 a SR-EU-13: configurar, cada valor al menos una vez")
        @CsvSource(delimiter = '|', value = {
                "SR-EU-01 = SR-MC-03 | R1 | P2 | G2 | OK",
                "SR-EU-02 | R2 | P3 | G1 | OK",
                "SR-EU-03 = SR-MC-02 | R3 | P4 | G1 | OK",
                "SR-EU-04 | R7 | P1 | G2 | OK",
                "SR-EU-05 | R1 | P9 | G2 | OK",
                "SR-EU-06 | R4 | P2 | G2 | DI(rol)",
                "SR-EU-07 | R5 | P2 | G2 | DI(rol)",
                "SR-EU-08 | R6 | P2 | G2 | NE",
                "SR-EU-09 | R1 | P5 | G2 | DI(lista)",
                "SR-EU-10 | R1 | P6 | G2 | DI(vacío)",
                "SR-EU-11 | R1 | P7 | G2 | DI(vacío)",
                "SR-EU-12 | R1 | P8 | G2 | DI(VOLAR)",
                "SR-EU-13 = SR-MC-01 | R3 | P2 | G2 | CF"})
        void configurarEachUse(String id, String rol, String permisos, String gestion, String esperado) {
            comprobarConfigurar(id, rol, permisos, gestion, esperado);
        }

        @Test
        @DisplayName("SO-EU-01: consultar devuelve los 4 roles, en orden, con sus permisos por defecto")
        void consultarPorDefecto() {
            List<RolPermisos> roles = servicio.consultar();

            assertEquals(List.of("PACIENTE", "MEDICO", "PERSONAL_ADMINISTRATIVO", "ADMINISTRADOR"),
                    roles.stream().map(RolPermisos::rol).toList());
            for (RolPermisos rol : roles) {
                assertEquals(codigos(PermisosPorDefecto.de(Rol.valueOf(rol.rol()))), rol.permisos(), rol.rol());
            }
            assertEquals("Médico", roles.get(1).nombre());
        }

        @Test
        @DisplayName("SO-EU-02: consultar refleja lo configurado")
        void consultarTrasConfigurar() {
            servicio.configurar("PACIENTE", List.of("CONSULTAR_CITAS"));

            assertEquals(List.of("CONSULTAR_CITAS"), servicio.consultar().get(0).permisos());
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SE-EU-01 a SE-EU-06: restablecer")
        @CsvSource(delimiter = '|', value = {
                "SE-EU-01 | R1 | OK",
                "SE-EU-02 | R2 | OK",
                "SE-EU-03 | R3 | OK",
                "SE-EU-04 | R4 | DI(rol)",
                "SE-EU-05 | R5 | DI(rol)",
                "SE-EU-06 | R6 | NE"})
        void restablecerEachUse(String id, String codigoRol, String esperado) {
            String rol = rol(codigoRol);
            // Antes se deja el rol (si existe) con un solo permiso, para ver que restablecer lo cambia.
            Rol.desdeCodigo(rol).ifPresent(r -> repositorio.guardar(r, EnumSet.of(Permiso.GESTIONAR_ROLES_Y_PERMISOS)));
            try {
                RolPermisos resultado = servicio.restablecer(rol);
                assertEquals("OK", esperado, id);
                Rol r = Rol.desdeCodigo(rol).orElseThrow();
                assertEquals(codigos(PermisosPorDefecto.de(r)), resultado.permisos(), id);
                assertEquals(PermisosPorDefecto.de(r), repositorio.permisos(r), id);
            } catch (DatosRolInvalidosException e) {
                assertEquals("DI(rol)", esperado, id);
                assertEquals(ServicioRolesImpl.ROL_OBLIGATORIO, e.getMessage(), id);
            } catch (RolNoEncontradoException e) {
                assertEquals("NE", esperado, id);
                assertEquals("No existe el rol JEFE.", e.getMessage(), id);
            }
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("ST-EU-01 a ST-EU-04: tienePermiso")
        @CsvSource(delimiter = '|', value = {
                "ST-EU-01 | MEDICO | SOLICITAR_PRUEBAS | true",
                "ST-EU-02 | PACIENTE | SOLICITAR_PRUEBAS | false",
                "ST-EU-03 | | SOLICITAR_PRUEBAS | false",
                "ST-EU-04 | MEDICO | | false"})
        void tienePermisoEachUse(String id, String rol, String permiso, boolean esperado) {
            assertEquals(esperado, servicio.tienePermiso(rol == null ? null : Rol.valueOf(rol),
                    permiso == null ? null : Permiso.valueOf(permiso)), id);
        }

        @Test
        @DisplayName("ST-EU-05: tienePermiso refleja lo configurado")
        void tienePermisoTrasConfigurar() {
            servicio.configurar("MEDICO", List.of("CONSULTAR_CITAS"));

            assertFalse(servicio.tienePermiso(Rol.MEDICO, Permiso.SOLICITAR_PRUEBAS));
            assertTrue(servicio.tienePermiso(Rol.MEDICO, Permiso.CONSULTAR_CITAS));
        }

        @Test
        @DisplayName("SK-EU-01: sin repositorio no se puede crear el servicio")
        void constructorSinRepositorio() {
            assertThrows(NullPointerException.class, () -> new ServicioRolesImpl(null));
        }
    }

    @Nested
    @DisplayName("SR · Pairwise (rol × permisos × gestión)")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SR-PW-01 a SR-PW-20: 20 casos cubren los 38 pares (PICT, CdU34-SR)")
        @CsvFileSource(resources = "/cdu34/sr-pairwise.csv", delimiter = '|', numLinesToSkip = 1)
        void configurarPairwise(String id, String rol, String permisos, String gestion, String esperado) {
            comprobarConfigurar(id, rol, permisos, gestion, esperado);
        }
    }

    @Nested
    @DisplayName("SR · Valores límite")
    class ValoresLimite {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SR-VL-01 a SR-VL-05: tamaño de la lista (0, 1, 16, 17 y 18 con un repetido)")
        @CsvSource(delimiter = '|', value = {
                "SR-VL-01 | PACIENTE | 0 | OK | 0",
                "SR-VL-02 | ADMINISTRADOR | 1 | OK | 1",
                "SR-VL-03 | ADMINISTRADOR | 16 | CF | 0",
                "SR-VL-04 | ADMINISTRADOR | 17 | OK | 17",
                "SR-VL-05 | MEDICO | 18 | OK | 17"})
        void tamanoDeLaLista(String id, String rol, int tamano, String esperado, int guardados) {
            List<String> permisos = switch (tamano) {
                case 0 -> List.of();
                case 1 -> List.of(GESTION);
                case 16 -> todosMenosGestion();
                case 17 -> todos();
                default -> {
                    List<String> lista = new ArrayList<>(todos());
                    lista.add("CONSULTAR_CITAS");
                    yield lista;
                }
            };
            try {
                RolPermisos resultado = servicio.configurar(rol, permisos);
                assertEquals("OK", esperado, id);
                assertEquals(guardados, resultado.permisos().size(), id);
                assertEquals(guardados, repositorio.permisos(Rol.valueOf(rol)).size(), id);
            } catch (ConfiguracionRolConflictoException e) {
                assertEquals("CF", esperado, id);
            }
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SR-VL-06 a SR-VL-08: códigos de rol en el límite de ADMINISTRADOR")
        @CsvSource(delimiter = '|', value = {
                "SR-VL-06 | ADMINISTRADOR | OK",
                "SR-VL-07 | ADMINISTRADO | NE",
                "SR-VL-08 | ADMINISTRADORX | NE"})
        void codigoDeRol(String id, String rol, String esperado) {
            try {
                servicio.configurar(rol, List.of(GESTION));
                assertEquals("OK", esperado, id);
            } catch (RolNoEncontradoException e) {
                assertEquals("NE", esperado, id);
                assertEquals("No existe el rol " + rol + ".", e.getMessage(), id);
            }
        }
    }

    @Nested
    @DisplayName("SR · Conjetura de errores")
    class ConjeturaErrores {

        @Test
        @DisplayName("SR-CE-01: cambiar la lista después de guardar no cambia lo guardado")
        void listaDeEntradaCopiada() {
            List<String> permisos = new ArrayList<>(List.of("CONSULTAR_CITAS"));
            servicio.configurar("PACIENTE", permisos);

            permisos.add("SOLICITAR_PRUEBAS");

            assertEquals(EnumSet.of(Permiso.CONSULTAR_CITAS), repositorio.permisos(Rol.PACIENTE));
        }

        @Test
        @DisplayName("SR-CE-02: la lista devuelta no se puede modificar")
        void resultadoInmutable() {
            RolPermisos resultado = servicio.configurar("PACIENTE", List.of("CONSULTAR_CITAS"));

            assertThrows(UnsupportedOperationException.class, () -> resultado.permisos().add("SOLICITAR_PRUEBAS"));
        }

        @Test
        @DisplayName("SR-CE-03: si un permiso no existe no se guarda ninguno")
        void rechazoNoGuardaNada() {
            assertThrows(DatosRolInvalidosException.class,
                    () -> servicio.configurar("MEDICO", List.of("CONSULTAR_CITAS", "VOLAR")));

            assertEquals(PermisosPorDefecto.de(Rol.MEDICO), repositorio.permisos(Rol.MEDICO));
        }

        @Test
        @DisplayName("SR-CE-04: si el administrador perdería la gestión, no cambia nada")
        void conflictoNoGuardaNada() {
            assertThrows(ConfiguracionRolConflictoException.class,
                    () -> servicio.configurar("ADMINISTRADOR", List.of()));

            assertTrue(repositorio.permisos(Rol.ADMINISTRADOR).contains(Permiso.GESTIONAR_ROLES_Y_PERMISOS));
        }

        @Test
        @DisplayName("SR-CE-05: funciona con el idioma del sistema en turco (la i minúscula)")
        void idiomaTurco() {
            Locale anterior = Locale.getDefault();
            try {
                Locale.setDefault(Locale.forLanguageTag("tr-TR"));
                RolPermisos resultado = servicio.configurar("medico", List.of("consultar_historial"));
                assertEquals("MEDICO", resultado.rol());
                assertEquals(List.of("CONSULTAR_HISTORIAL"), resultado.permisos());
            } finally {
                Locale.setDefault(anterior);
            }
        }

        @Test
        @DisplayName("SR-CE-06: configurar un rol no cambia los demás")
        void soloCambiaElRolIndicado() {
            servicio.configurar("PACIENTE", List.of());

            for (Rol rol : List.of(Rol.MEDICO, Rol.PERSONAL_ADMINISTRATIVO, Rol.ADMINISTRADOR)) {
                assertEquals(PermisosPorDefecto.de(rol), repositorio.permisos(rol), rol.name());
            }
        }
    }

    // ---------------------------------------------------------------------------------------------

    private void comprobarConfigurar(String id, String codigoRol, String codigoPermisos, String gestion,
            String esperado) {
        String rol = rol(codigoRol);
        List<String> permisos = permisos(codigoPermisos, gestion);
        try {
            RolPermisos resultado = servicio.configurar(rol, permisos);
            if (!esperado.equals("OK")) {
                fail(id + ": se esperaba " + esperado + " y se ha guardado " + resultado);
            }
            Rol guardado = Rol.desdeCodigo(rol).orElseThrow();
            Set<Permiso> esperados = esperados(codigoPermisos, gestion);
            assertEquals(guardado.name(), resultado.rol(), id);
            assertEquals(guardado.nombre(), resultado.nombre(), id);
            assertEquals(codigos(esperados), resultado.permisos(), id);
            assertEquals(esperados, repositorio.permisos(guardado), id);
        } catch (DatosRolInvalidosException e) {
            String mensaje = switch (esperado) {
                case "DI(rol)" -> ServicioRolesImpl.ROL_OBLIGATORIO;
                case "DI(lista)" -> ServicioRolesImpl.PERMISOS_OBLIGATORIOS;
                case "DI(vacío)" -> ServicioRolesImpl.PERMISO_VACIO;
                case "DI(VOLAR)" -> "No existe el permiso VOLAR.";
                default -> fail(id + ": no se esperaba " + e.getMessage());
            };
            assertEquals(mensaje, e.getMessage(), id);
        } catch (RolNoEncontradoException e) {
            assertEquals("NE", esperado, id);
            assertEquals("No existe el rol JEFE.", e.getMessage(), id);
        } catch (ConfiguracionRolConflictoException e) {
            assertEquals("CF", esperado, id);
            assertEquals(ServicioRolesImpl.ADMINISTRADOR_SIN_GESTION, e.getMessage(), id);
            assertTrue(repositorio.permisos(Rol.ADMINISTRADOR).contains(Permiso.GESTIONAR_ROLES_Y_PERMISOS), id);
        }
    }

    /** Valores del apartado 3 del diseño para el rol. */
    private static String rol(String codigo) {
        return switch (codigo) {
            case "R1" -> "MEDICO";
            case "R2" -> " medico ";
            case "R3" -> "ADMINISTRADOR";
            case "R4" -> null;
            case "R5" -> "   ";
            case "R6" -> "JEFE";
            case "R7" -> "PACIENTE";
            default -> throw new IllegalArgumentException(codigo);
        };
    }

    /** Valores del apartado 3 del diseño para la lista (sin GESTIONAR_ROLES_Y_PERMISOS) y la gestión. */
    private static List<String> permisos(String codigo, String gestion) {
        List<String> lista = switch (codigo) {
            case "P1" -> new ArrayList<>();
            case "P2" -> new ArrayList<>(List.of("CONSULTAR_CITAS"));
            case "P3" -> new ArrayList<>(List.of("CONSULTAR_CITAS", "SOLICITAR_PRUEBAS", "CONSULTAR_CITAS"));
            case "P4" -> new ArrayList<>(todosMenosGestion());
            case "P5" -> null;
            case "P6" -> new ArrayList<>(Arrays.asList("CONSULTAR_CITAS", null));
            case "P7" -> new ArrayList<>(List.of("CONSULTAR_CITAS", "  "));
            case "P8" -> new ArrayList<>(List.of("CONSULTAR_CITAS", "VOLAR"));
            case "P9" -> new ArrayList<>(List.of(" consultar_citas ", "Solicitar_Pruebas"));
            default -> throw new IllegalArgumentException(codigo);
        };
        if (lista != null && gestion.equals("G1")) {
            lista.add(GESTION);
        }
        return lista;
    }

    private static Set<Permiso> esperados(String codigo, String gestion) {
        Set<Permiso> esperados = switch (codigo) {
            case "P1" -> EnumSet.noneOf(Permiso.class);
            case "P2" -> EnumSet.of(Permiso.CONSULTAR_CITAS);
            case "P3", "P9" -> EnumSet.of(Permiso.CONSULTAR_CITAS, Permiso.SOLICITAR_PRUEBAS);
            case "P4" -> EnumSet.complementOf(EnumSet.of(Permiso.GESTIONAR_ROLES_Y_PERMISOS));
            default -> throw new IllegalArgumentException(codigo);
        };
        if (gestion.equals("G1")) {
            esperados.add(Permiso.GESTIONAR_ROLES_Y_PERMISOS);
        }
        return esperados;
    }

    private static List<String> todos() {
        return Arrays.stream(Permiso.values()).map(Permiso::name).toList();
    }

    private static List<String> todosMenosGestion() {
        return todos().stream().filter(p -> !p.equals(GESTION)).toList();
    }

    private static List<String> codigos(Set<Permiso> permisos) {
        return permisos.stream().sorted().map(Permiso::name).toList();
    }
}
