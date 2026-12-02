package es.uclm.esi.iso2.radiodiagnostico.informe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU17, unidad MI: {@code guardar} y {@code contar}. Diseño: docs/testing/CdU17-diseno-pruebas.md
 * (4.4 y 7.3). Con dos variables, pairwise coincide con el producto cartesiano y contiene a each use.
 */
@DisplayName("CdU17 · ImagenRepositorioEnMemoria")
class ImagenRepositorioEnMemoriaCdU17Test {

    private static final Imagen IMG_001 = imagen("IMG-001");
    private static final Imagen N1 = imagen("IMG-002");

    private final ImagenRepositorioEnMemoria repositorio = new ImagenRepositorioEnMemoria();

    @Nested
    @DisplayName("MI · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("MI-PW-01 a MI-PW-04")
        @CsvSource({"MI-PW-01, E1, contar, 0", "MI-PW-02, E2, contar, 1",
                "MI-PW-03, E1, guardar, 1", "MI-PW-04, E2, guardar, 2"})
        void contarYGuardarEachUse(String id, String lista, String operacion, int total) {
            preparar(lista);
            if (operacion.equals("guardar")) {
                repositorio.guardar(N1);
                assertEquals(Optional.of(N1), repositorio.buscarPorId("IMG-002"), id);
            }
            assertEquals(total, repositorio.contar(), id);
        }
    }

    @Nested
    @DisplayName("MI · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("Posible fallo PF-7: guardar(null)")
        @CsvSource({"MI-PW-05, E1, 0", "MI-PW-06, E2, 1"})
        void posibleFalloPf7Pairwise(String id, String lista, int total) {
            preparar(lista);
            assertThrows(NullPointerException.class, () -> repositorio.guardar(null), id);
            assertEquals(total, repositorio.contar(), id);
        }
    }

    private void preparar(String lista) {
        if (lista.equals("E2")) {
            repositorio.guardar(IMG_001);
        }
    }

    private static Imagen imagen(String id) {
        return new Imagen(id, "INF-001", "12345678Z", "MED-001", "Radiografía", "torax.dcm",
                new byte[] {1, 2, 3}, LocalDateTime.of(2026, 11, 18, 10, 0), "pacs-test/" + id);
    }
}
