package es.uclm.esi.iso2.radiodiagnostico.informe;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU19, unidades MP ({@code buscarPorPaciente}) y MB ({@code buscarPorId}) de
 * {@link ImagenRepositorioEnMemoria}. Diseño: docs/testing/CdU19-diseno-pruebas.md.
 */
@DisplayName("CdU19 · ImagenRepositorioEnMemoria")
class ImagenRepositorioEnMemoriaCdU19Test {

    /** Z2: IMG-001 y IMG-002 de 12345678Z, IMG-003 de 01234567L. Z1: repositorio vacío. */
    private static ImagenRepositorioEnMemoria repositorio(String z) {
        ImagenRepositorioEnMemoria repositorio = new ImagenRepositorioEnMemoria();
        if (z.equals("Z2")) {
            repositorio.guardar(imagen("IMG-001", "12345678Z"));
            repositorio.guardar(imagen("IMG-002", "12345678Z"));
            repositorio.guardar(imagen("IMG-003", "01234567L"));
        }
        return repositorio;
    }

    @Nested
    @DisplayName("MP · Pairwise (= producto cartesiano)")
    class BuscarPorPaciente {

        @ParameterizedTest(name = "{0}")
        @DisplayName("MP-PW-01 a MP-PW-08")
        @CsvSource(delimiter = '|', nullValues = "NULL", value = {
                "MP-PW-01 = MP-DC-01 | 12345678Z | Z2 | IMG-001 IMG-002",
                "MP-PW-02 | 12345678z | Z2 | IMG-001 IMG-002",
                "MP-PW-03 = MP-DC-02 | 99999999R | Z2 | ''",
                "MP-PW-04 | NULL | Z2 | ''",
                "MP-PW-05 | 12345678Z | Z1 | ''",
                "MP-PW-06 | 12345678z | Z1 | ''",
                "MP-PW-07 | 99999999R | Z1 | ''",
                "MP-PW-08 | NULL | Z1 | ''"})
        void buscar(String id, String dni, String z, String esperado) {
            List<String> ids = repositorio(z).buscarPorPaciente(dni).stream().map(Imagen::id).toList();
            assertEquals(esperado.isBlank() ? List.of() : Arrays.asList(esperado.split(" ")), ids, id);
        }
    }

    @Nested
    @DisplayName("MB · Each use")
    class BuscarPorId {

        @ParameterizedTest(name = "{0}")
        @DisplayName("MB-EU-01 a MB-EU-05")
        @CsvSource(delimiter = '|', nullValues = "NULL", value = {
                "MB-EU-01 | IMG-002 | Z2 | IMG-002",
                "MB-EU-02 | IMG-999 | Z2 | ''",
                "MB-EU-03 | img-002 | Z2 | ''",
                "MB-EU-04 | NULL | Z2 | ''",
                "MB-EU-05 | IMG-002 | Z1 | ''"})
        void buscar(String id, String idImagen, String z, String esperado) {
            Optional<String> encontrada = repositorio(z).buscarPorId(idImagen).map(Imagen::id);
            assertEquals(esperado.isBlank() ? Optional.empty() : Optional.of(esperado), encontrada, id);
        }
    }

    private static Imagen imagen(String id, String dni) {
        return new Imagen(id, "INF-001", dni, "MED-001", "Radiografía", "torax.png",
                new byte[] {1}, LocalDateTime.of(2026, 11, 2, 9, 0), "pacs://" + id);
    }
}
