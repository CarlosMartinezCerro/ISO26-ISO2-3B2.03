package es.uclm.esi.iso2.radiodiagnostico.estadisticas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("CdU36 · ResultadoEstadisticas del servidor")
class ResultadoEstadisticasCdU36Test {

    @Test
    @DisplayName("DT-EU-06: error crea resultado incorrecto sin estadísticas")
    void error() {
        ResultadoEstadisticas resultado = ResultadoEstadisticas.error("mensaje de error");

        assertFalse(resultado.correcto());
        assertEquals("mensaje de error", resultado.mensaje());
        assertNull(resultado.estadisticas());
    }

    @Test
    @DisplayName("DT-EU-07: acepta mensaje null sin alterarlo")
    void errorConMensajeNulo() {
        assertNull(ResultadoEstadisticas.error(null).mensaje());
    }
}
