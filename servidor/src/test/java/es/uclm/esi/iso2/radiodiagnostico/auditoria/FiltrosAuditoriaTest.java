package es.uclm.esi.iso2.radiodiagnostico.auditoria;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("CdU35 · FiltrosAuditoria")
class FiltrosAuditoriaTest {
    @Test
    @DisplayName("FA-VL-01: acepta fecha igual y límites de página")
    void fechaIgualYPaginaMinima() {
        Instant instante = Instant.parse("2026-12-01T10:00:00Z");
        FiltrosAuditoria filtros = new FiltrosAuditoria(instante, instante, "  ", null, null, null, 0, 1);

        assertEquals(0, filtros.pagina());
        assertEquals(1, filtros.tamanoPagina());
        assertNull(filtros.accion());
    }

    @Test
    @DisplayName("FA-VL-02: acepta tamaño máximo de página")
    void tamanioMaximo() {
        assertEquals(100, new FiltrosAuditoria(null, null, null, null, null, null, 0, 100).tamanoPagina());
    }

    @Test
    @DisplayName("FA-CE-01: rechaza rango invertido")
    void rangoInvertido() {
        assertThrows(IllegalArgumentException.class, () -> new FiltrosAuditoria(
                Instant.parse("2026-12-02T00:00:00Z"), Instant.parse("2026-12-01T00:00:00Z"),
                null, null, null, null, 0, 25));
    }

    @Test
    @DisplayName("FA-CE-02: rechaza tamaño superior al límite")
    void tamanioExcesivo() {
        assertThrows(IllegalArgumentException.class, () -> new FiltrosAuditoria(
                null, null, null, null, null, null, 0, 101));
    }

    @Test
    @DisplayName("FA-CE-02: rechaza resultados que no pertenecen al dominio")
    void resultadoInexistente() {
        assertThrows(IllegalArgumentException.class, () -> new FiltrosAuditoria(
                null, null, null, null, "BORRADO", null, 0, 25));
    }
}
