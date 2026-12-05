package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU2, unidades MB y MA ({@code buscarPorId} y {@code actualizar}). Diseño:
 * docs/testing/CdU2-diseno-pruebas.md (4.3 y 7.2). Con dos variables, pairwise coincide con el
 * producto cartesiano.
 */
@DisplayName("CdU2 · CitaRepositorioEnMemoria")
class CitaRepositorioEnMemoriaCdU2Test {

    private static final String DNI = "12345678Z";
    private static final LocalDateTime FECHA = LocalDateTime.of(2099, 1, 1, 9, 30);
    private static final Cita ASIGNADA = cita("CITA-SOL-001", EstadoCita.ASIGNADA);
    private static final Cita U1 = cita("CITA-SOL-001", EstadoCita.CONFIRMADA);
    private static final Cita U2 = cita("CITA-SOL-999", EstadoCita.CONFIRMADA);

    private final CitaRepositorioEnMemoria repositorio = new CitaRepositorioEnMemoria();

    @Nested
    @DisplayName("MB y MA · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("MB: buscarPorId")
        @CsvSource({"MB-PW-02, E1, CITA-SOL-999, ", "MB-PW-04, E2, CITA-SOL-001, CITA-SOL-001",
                "MB-PW-06, E2, , "})
        void buscarPorIdEachUse(String id, String lista, String buscado, String encontrado) {
            preparar(lista);

            assertEquals(encontrado == null ? Optional.empty() : Optional.of(ASIGNADA),
                    repositorio.buscarPorId(buscado), id);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("MA: actualizar")
        @CsvSource({"MA-PW-02, E2, U1, CONFIRMADA", "MA-PW-04, E2, U2, ASIGNADA"})
        void actualizarEachUse(String id, String lista, String cita, String estadoFinal) {
            preparar(lista);

            repositorio.actualizar(cita.equals("U1") ? U1 : U2);

            assertEquals(List.of(cita("CITA-SOL-001", EstadoCita.valueOf(estadoFinal))),
                    repositorio.buscarPorDniPaciente(DNI), id);
        }

        @Test
        @DisplayName("MA-PW-06: actualizar(null) con la cita guardada")
        void actualizarNuloEachUse() {
            preparar("E2");

            assertThrows(NullPointerException.class, () -> repositorio.actualizar(null));
            assertEquals(List.of(ASIGNADA), repositorio.buscarPorDniPaciente(DNI));
        }
    }

    @Nested
    @DisplayName("MB y MA · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("MB con la lista vacía")
        @CsvSource({"MB-PW-01, CITA-SOL-001", "MB-PW-03, "})
        void buscarEnListaVaciaPairwise(String id, String buscado) {
            assertEquals(Optional.empty(), repositorio.buscarPorId(buscado), id);
        }

        @Test
        @DisplayName("MB-PW-05: la cita no existe")
        void buscarInexistentePairwise() {
            preparar("E2");

            assertEquals(Optional.empty(), repositorio.buscarPorId("CITA-SOL-999"));
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("MA con la lista vacía")
        @CsvSource({"MA-PW-01, U1", "MA-PW-03, U2"})
        void actualizarEnListaVaciaPairwise(String id, String cita) {
            repositorio.actualizar(cita.equals("U1") ? U1 : U2);

            assertEquals(List.of(), repositorio.buscarPorDniPaciente(DNI), id);
        }

        @Test
        @DisplayName("MA-PW-05 · Posible fallo PF-13: actualizar(null) con la lista vacía")
        void posibleFalloPf13Pairwise() {
            assertThrows(NullPointerException.class, () -> repositorio.actualizar(null));
        }
    }

    private void preparar(String lista) {
        if (lista.equals("E2")) {
            repositorio.guardar(ASIGNADA);
        }
    }

    private static Cita cita(String id, EstadoCita estado) {
        return new Cita(id, "SOL-001", DNI, "Radiografía", FECHA, "SALA-RX-1", estado);
    }
}
