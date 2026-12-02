package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU25, unidad ME: {@link CitaRepositorioEnMemoria#existeCitaEn}. Diseño: docs/testing/CdU25-diseno-pruebas.md.
 * Z2: el repositorio tiene una cita en SALA-RX-1 el 17/11/2026 a las 10:00.
 */
@DisplayName("CdU25 · CitaRepositorioEnMemoria.existeCitaEn")
class CitaRepositorioEnMemoriaCdU25Test {

    private static final LocalDateTime F = LocalDateTime.of(2026, 11, 17, 10, 0);
    private static final Map<String, String> SALAS = new java.util.HashMap<>(Map.of(
            "Q1", "SALA-RX-1", "Q2", "SALA-RX-2", "Q3", "sala-rx-1"));
    private static final Map<String, LocalDateTime> FECHAS = new java.util.HashMap<>(Map.of(
            "T1", F, "T2", F.plusMinutes(1), "T3", F.plusNanos(1)));

    @ParameterizedTest(name = "{0}")
    @DisplayName("ME-PW-01 a ME-PW-16 (= producto cartesiano de Q y T, con Z repartido)")
    @CsvSource(delimiter = '|', textBlock = """
            ME-PW-01 | Q1 T1 Z1 | false
            ME-PW-02 | Q1 T2 Z2 | false
            ME-PW-03 | Q1 T3 Z1 | false
            ME-PW-04 | Q1 T4 Z2 | false
            ME-PW-05 | Q2 T1 Z2 | false
            ME-PW-06 | Q2 T2 Z1 | false
            ME-PW-07 | Q2 T3 Z2 | false
            ME-PW-08 | Q2 T4 Z1 | false
            ME-PW-09 | Q3 T1 Z2 | false
            ME-PW-10 | Q3 T2 Z1 | false
            ME-PW-11 | Q3 T3 Z2 | false
            ME-PW-12 | Q3 T4 Z1 | false
            ME-PW-13 | Q4 T1 Z1 | false
            ME-PW-14 | Q4 T2 Z2 | false
            ME-PW-15 | Q4 T3 Z1 | false
            ME-PW-16 | Q4 T4 Z2 | false
            ME-DC-01 | Q1 T1 Z2 | true
            """)
    void existeCitaEn(String id, String entradas, boolean esperado) {
        String[] v = entradas.split(" ");
        CitaRepositorioEnMemoria repositorio = new CitaRepositorioEnMemoria();
        if (v[2].equals("Z2")) {
            repositorio.guardar(new Cita("CITA-SOL-900", "SOL-900", "87654321X", "TAC", F, "SALA-RX-1",
                    EstadoCita.ASIGNADA));
        }
        // Q4 y T4 son null: no están en los mapas.
        assertEquals(esperado, repositorio.existeCitaEn(SALAS.get(v[0]), FECHAS.get(v[1])), id);
    }
}
