package es.uclm.esi.iso2.radiodiagnostico.estadisticas;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("CdU36 · DTO ResultadoEstadisticas del cliente")
class ResultadoEstadisticasCdU36Test {

    @Test
    @DisplayName("DT-EU-06: conserva los tres campos recibidos")
    void conservaCampos() {
        Estadisticas estadisticas = new Estadisticas(null, null, null, null, null,
                null, null, null, null, null, null, null);
        ResultadoEstadisticas resultado = new ResultadoEstadisticas(false, "mensaje", estadisticas);

        assertEquals(false, resultado.correcto());
        assertEquals("mensaje", resultado.mensaje());
        assertEquals(estadisticas, resultado.estadisticas());
    }
}
