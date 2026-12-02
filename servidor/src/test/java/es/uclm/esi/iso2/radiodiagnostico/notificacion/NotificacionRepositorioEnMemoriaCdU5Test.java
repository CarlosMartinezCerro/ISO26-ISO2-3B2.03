package es.uclm.esi.iso2.radiodiagnostico.notificacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU5, unidades MR ({@code buscarPorPaciente}), MC ({@code contar}) y MG ({@code guardar}) de
 * {@link NotificacionRepositorioEnMemoria}. Diseño: docs/testing/CdU5-diseno-pruebas.md.
 */
@DisplayName("CdU5 · NotificacionRepositorioEnMemoria")
class NotificacionRepositorioEnMemoriaCdU5Test {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 2, 10, 0);

    /**
     * Z1 vacío. Z2: NOT-001 (hace 3 días), NOT-002 de otro paciente, NOT-003 (hace 1 día), guardadas en desorden.
     * Z3: NOT-009 y NOT-010 a la misma hora. Z4: NOT-999 y NOT-1000 a la misma hora.
     */
    private static NotificacionRepositorioEnMemoria repositorio(String z) {
        NotificacionRepositorioEnMemoria repositorio = new NotificacionRepositorioEnMemoria();
        switch (z) {
            case "Z1" -> { }
            case "Z2" -> {
                repositorio.guardar(n("NOT-003", "12345678Z", FECHA.minusDays(1)));
                repositorio.guardar(n("NOT-001", "12345678Z", FECHA.minusDays(3)));
                repositorio.guardar(n("NOT-002", "87654321X", FECHA.minusDays(2)));
            }
            case "Z3" -> {
                repositorio.guardar(n("NOT-009", "12345678Z", FECHA));
                repositorio.guardar(n("NOT-010", "12345678Z", FECHA));
            }
            case "Z4" -> {
                repositorio.guardar(n("NOT-999", "12345678Z", FECHA));
                repositorio.guardar(n("NOT-1000", "12345678Z", FECHA));
            }
            default -> throw new IllegalArgumentException(z);
        }
        return repositorio;
    }

    @Nested
    @DisplayName("MR · Pairwise (= producto cartesiano)")
    class Buscar {

        @ParameterizedTest(name = "{0}")
        @DisplayName("MR-PW-01 a MR-PW-16")
        @CsvSource(delimiter = '|', nullValues = "NULL", value = {
                "MR-PW-01 | 12345678Z | Z1 | ''",
                "MR-PW-02 = MR-DC-01 | 12345678Z | Z2 | NOT-003 NOT-001",
                "MR-PW-03 | 12345678Z | Z3 | NOT-010 NOT-009",
                "MR-PW-04 (PF-2) | 12345678Z | Z4 | NOT-1000 NOT-999",
                "MR-PW-05 | 12345678z | Z1 | ''",
                "MR-PW-06 | 12345678z | Z2 | NOT-003 NOT-001",
                "MR-PW-07 | 12345678z | Z3 | NOT-010 NOT-009",
                "MR-PW-08 (PF-2) | 12345678z | Z4 | NOT-1000 NOT-999",
                "MR-PW-09 | 99999999R | Z1 | ''",
                "MR-PW-10 = MR-DC-02 | 99999999R | Z2 | ''",
                "MR-PW-11 | 99999999R | Z3 | ''",
                "MR-PW-12 | 99999999R | Z4 | ''",
                "MR-PW-13 | NULL | Z1 | ''",
                "MR-PW-14 | NULL | Z2 | ''",
                "MR-PW-15 | NULL | Z3 | ''",
                "MR-PW-16 | NULL | Z4 | ''"})
        void buscar(String id, String dni, String z, String esperado) {
            List<String> ids = repositorio(z).buscarPorPaciente(dni).stream().map(Notificacion::id).toList();
            assertEquals(esperado.isBlank() ? List.of() : Arrays.asList(esperado.split(" ")), ids, id);
        }
    }

    @Nested
    @DisplayName("MC y MG · Each use")
    class ContarYGuardar {

        @ParameterizedTest(name = "{0}")
        @DisplayName("MC-EU-01 a MC-EU-04")
        @CsvSource(delimiter = '|', value = {"MC-EU-01 | Z1 | 0", "MC-EU-02 | Z2 | 3", "MC-EU-03 | Z3 | 2",
                "MC-EU-04 | Z4 | 2"})
        void contar(String id, String z, int esperado) {
            assertEquals(esperado, repositorio(z).contar(), id);
        }

        @Test
        @DisplayName("MG-EU-01: lo guardado se cuenta y se devuelve tal cual")
        void guardar() {
            NotificacionRepositorioEnMemoria repositorio = repositorio("Z2");
            Notificacion nueva = n("NOT-004", "12345678Z", FECHA);
            repositorio.guardar(nueva);
            assertEquals(4, repositorio.contar());
            assertSame(nueva, repositorio.buscarPorPaciente("12345678Z").get(0));
        }
    }

    private static Notificacion n(String id, String dni, LocalDateTime fecha) {
        return new Notificacion(id, dni, TipoNotificacion.GENERAL, CanalNotificacion.SMS, "600111222", "Asunto",
                "Mensaje", fecha);
    }
}
