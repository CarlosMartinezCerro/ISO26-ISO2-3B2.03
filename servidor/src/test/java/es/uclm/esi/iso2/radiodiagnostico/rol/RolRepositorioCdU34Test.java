package es.uclm.esi.iso2.radiodiagnostico.rol;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU34, unidades RM ({@link RolRepositorioEnMemoria}), PD ({@link PermisosPorDefecto}) y RC
 * ({@code Rol.desdeCodigo} y {@code Permiso.desdeCodigo}). Diseño: docs/testing/CdU34-diseno-pruebas.md.
 */
@DisplayName("CdU34 · Repositorio, permisos por defecto y códigos")
class RolRepositorioCdU34Test {

    private final RolRepositorioEnMemoria repositorio = new RolRepositorioEnMemoria();

    @Nested
    @DisplayName("RM · Each use y conjetura de errores")
    class Repositorio {

        @Test
        @DisplayName("RM-EU-01: arranca con los permisos por defecto de los 4 roles")
        void arrancaConLosPermisosPorDefecto() {
            Map<Rol, Set<Permiso>> todos = repositorio.todos();

            assertEquals(List.of(Rol.values()), List.copyOf(todos.keySet()));
            for (Rol rol : Rol.values()) {
                assertEquals(PermisosPorDefecto.de(rol), todos.get(rol), rol.name());
            }
        }

        @Test
        @DisplayName("RM-EU-02: guardar sustituye los permisos del rol")
        void guardarSustituye() {
            repositorio.guardar(Rol.MEDICO, EnumSet.of(Permiso.CONSULTAR_CITAS));

            assertEquals(EnumSet.of(Permiso.CONSULTAR_CITAS), repositorio.permisos(Rol.MEDICO));
        }

        @Test
        @DisplayName("RM-CE-01: guardar un conjunto vacío que no es EnumSet no falla")
        void guardarConjuntoVacioNormal() {
            repositorio.guardar(Rol.PACIENTE, new HashSet<>());

            assertTrue(repositorio.permisos(Rol.PACIENTE).isEmpty());
        }

        @Test
        @DisplayName("RM-CE-02: cambiar el conjunto devuelto no cambia lo guardado")
        void permisosDevuelveCopia() {
            repositorio.permisos(Rol.PACIENTE).clear();
            repositorio.todos().get(Rol.MEDICO).clear();

            assertEquals(PermisosPorDefecto.de(Rol.PACIENTE), repositorio.permisos(Rol.PACIENTE));
            assertEquals(PermisosPorDefecto.de(Rol.MEDICO), repositorio.permisos(Rol.MEDICO));
        }

        @Test
        @DisplayName("RM-CE-03: cambiar el conjunto guardado después no cambia lo guardado")
        void guardarCopia() {
            Set<Permiso> permisos = EnumSet.of(Permiso.CONSULTAR_CITAS);
            repositorio.guardar(Rol.PACIENTE, permisos);

            permisos.add(Permiso.AUDITAR_ACCESOS);

            assertEquals(EnumSet.of(Permiso.CONSULTAR_CITAS), repositorio.permisos(Rol.PACIENTE));
        }

        @Test
        @DisplayName("RM-CE-04: rol o permisos null")
        void argumentosNull() {
            assertThrows(NullPointerException.class, () -> repositorio.permisos(null));
            assertThrows(NullPointerException.class, () -> repositorio.guardar(null, Set.of()));
            assertThrows(NullPointerException.class, () -> repositorio.guardar(Rol.MEDICO, null));
        }

        @Test
        @DisplayName("RM-CE-05: dos repositorios no comparten los permisos")
        void repositoriosIndependientes() {
            repositorio.guardar(Rol.PACIENTE, Set.of());

            assertEquals(PermisosPorDefecto.de(Rol.PACIENTE), new RolRepositorioEnMemoria().permisos(Rol.PACIENTE));
        }
    }

    @Nested
    @DisplayName("PD · Permisos por defecto (D-024)")
    class PorDefecto {

        @ParameterizedTest(name = "{0}")
        @DisplayName("PD-EU-01 a PD-EU-04: número de permisos de cada rol")
        @CsvSource({"PD-EU-01, PACIENTE, 4", "PD-EU-02, MEDICO, 10", "PD-EU-03, PERSONAL_ADMINISTRATIVO, 4",
                "PD-EU-04, ADMINISTRADOR, 4"})
        void numeroDePermisos(String id, String rol, int esperado) {
            assertEquals(esperado, PermisosPorDefecto.de(Rol.valueOf(rol)).size(), id);
        }

        @Test
        @DisplayName("PD-EU-05: el médico tiene los del paciente (hereda de él en el diagrama)")
        void medicoHeredaDelPaciente() {
            assertTrue(PermisosPorDefecto.de(Rol.MEDICO).containsAll(PermisosPorDefecto.de(Rol.PACIENTE)));
        }

        @Test
        @DisplayName("PD-EU-06: solo el administrador gestiona roles y permisos")
        void soloElAdministradorGestionaRoles() {
            for (Rol rol : Rol.values()) {
                assertEquals(rol == Rol.ADMINISTRADOR,
                        PermisosPorDefecto.de(rol).contains(Permiso.GESTIONAR_ROLES_Y_PERMISOS), rol.name());
            }
        }

        @Test
        @DisplayName("PD-CE-01: modificar lo devuelto no cambia los permisos por defecto")
        void copias() {
            PermisosPorDefecto.de(Rol.PACIENTE).clear();

            assertEquals(4, PermisosPorDefecto.de(Rol.PACIENTE).size());
            assertThrows(UnsupportedOperationException.class, () -> PermisosPorDefecto.todos().clear());
            assertThrows(UnsupportedOperationException.class,
                    () -> PermisosPorDefecto.todos().get(Rol.MEDICO).clear());
        }
    }

    @Nested
    @DisplayName("RC · Códigos de rol y de permiso (clases de equivalencia)")
    class Codigos {

        @ParameterizedTest(name = "{0}")
        @DisplayName("RC-EU-01 a RC-EU-06: Rol.desdeCodigo")
        @CsvSource(delimiter = '|', value = {
                "RC-EU-01 | MEDICO | MEDICO",
                "RC-EU-02 | ' personal_administrativo ' | PERSONAL_ADMINISTRATIVO",
                "RC-EU-03 | Médico | ",
                "RC-EU-04 | '' | ",
                "RC-EU-05 | JEFE | ",
                "RC-EU-06 | | "})
        void rolDesdeCodigo(String id, String codigo, String esperado) {
            Optional<Rol> rol = Rol.desdeCodigo(codigo);

            assertEquals(Optional.ofNullable(esperado).map(Rol::valueOf), rol, id);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("RC-EU-07 a RC-EU-10: Permiso.desdeCodigo")
        @CsvSource(delimiter = '|', value = {
                "RC-EU-07 | AUDITAR_ACCESOS | AUDITAR_ACCESOS",
                "RC-EU-08 | ' auditar_accesos ' | AUDITAR_ACCESOS",
                "RC-EU-09 | AUDITAR | ",
                "RC-EU-10 | | "})
        void permisoDesdeCodigo(String id, String codigo, String esperado) {
            assertEquals(Optional.ofNullable(esperado).map(Permiso::valueOf), Permiso.desdeCodigo(codigo), id);
        }

        @Test
        @DisplayName("RC-EU-11: el catálogo tiene los 17 permisos, en orden y con descripción")
        void catalogo() {
            List<PermisoDisponible> catalogo = PermisoDisponible.catalogo();

            assertEquals(17, catalogo.size());
            assertEquals(new PermisoDisponible("CONSULTAR_CITAS", "Consultar sus citas"), catalogo.get(0));
            assertFalse(catalogo.stream().anyMatch(p -> p.descripcion().isBlank()));
        }
    }
}
