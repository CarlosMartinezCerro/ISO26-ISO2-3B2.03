package es.uclm.esi.iso2.radiodiagnostico.informe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** CdU17, unidad PS. Diseño: docs/testing/CdU17-diseno-pruebas.md (4.4 y 6.3). */
@DisplayName("CdU17 · SistemaPacsSimulado")
class SistemaPacsSimuladoCdU17Test {

    private final SistemaPacsSimulado pacs = new SistemaPacsSimulado();

    @Nested
    @DisplayName("PS · Each use")
    class EachUse {

        @Test
        @DisplayName("PS-EU-01: la referencia incluye el DNI y el id")
        void archivaLaImagen() {
            Imagen imagen = new Imagen("IMG-001", "INF-001", "12345678Z", "MED-001", "Radiografía",
                    "torax.dcm", new byte[] {1, 2, 3}, LocalDateTime.of(2026, 11, 18, 10, 0), null);

            assertEquals("pacs://radiodiagnostico/12345678Z/IMG-001", pacs.archivar(imagen));
        }

        @Test
        @DisplayName("PS-EU-02: imagen null")
        void imagenNula() {
            assertThrows(NullPointerException.class, () -> pacs.archivar(null));
        }
    }
}
