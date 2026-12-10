package es.uclm.esi.iso2.radiodiagnostico.informeoperativo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/** CdU32, unidad FI ({@link FormatoInformeOperativo}). Diseño: docs/testing/CdU32-diseno-pruebas.md. */
@DisplayName("CdU32 · FormatoInformeOperativo")
class FormatoInformeOperativoCdU32Test {

    private static final LocalDate DIA = LocalDate.of(2026, 12, 1);

    @Nested
    @DisplayName("FI · Pairwise (agendas × motivos × espera × sin fecha)")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("FI-PW-01 a FI-PW-09: 9 casos cubren los 37 pares (PICT, CdU32-FI)")
        @CsvFileSource(resources = "/cdu32/fi-pairwise.csv", delimiter = '|', numLinesToSkip = 1)
        void secciones(String id, String agendas, String motivos, String espera, String sinFecha) {
            int numAgendas = agendas.charAt(1) - '0';
            int numMotivos = motivos.charAt(1) - '0';
            String texto = FormatoInformeOperativo.texto(informe(numAgendas, numMotivos,
                    espera.equals("E1"), sinFecha.equals("F1")));

            assertTrue(texto.startsWith("INFORME OPERATIVO del 01/12/2026 al 31/12/2026\n"), id);
            assertEquals(numAgendas == 0, texto.contains("No hay agendas en el periodo."), id);
            assertEquals(numAgendas > 0, texto.contains("Total: "), id);
            assertEquals(numAgendas, texto.split("huecos \\(", -1).length - 1, id);
            assertEquals(espera.equals("E0"), texto.contains("No hay citas con la fecha de la solicitud conocida."), id);
            assertEquals(sinFecha.equals("F1"), texto.contains("Sin fecha de solicitud (no cuentan): 2"), id);
            assertEquals(numMotivos, texto.split("\n   - ", -1).length - 1, id);
            assertTrue(texto.contains("3. CANCELACIONES\n"), id);
        }
    }

    @Nested
    @DisplayName("FI · Each use y valores límite")
    class EachUse {

        @Test
        @DisplayName("FI-EU-01: texto completo de un informe con una agenda, espera y un motivo")
        void textoCompleto() {
            String esperado = """
                    INFORME OPERATIVO del 01/12/2026 al 31/12/2026

                    1. OCUPACIÓN DE LAS AGENDAS
                       01/12/2026 · sala S1 · médico 11111111H · 09:00-11:00: 1 de 4 huecos (25,0 %)
                       Total: 1 de 4 huecos ocupados (25,0 %)

                    2. TIEMPOS DE ESPERA (de la solicitud a la cita)
                       Citas: 3 · media: 4,3 días · mínimo: 2 días · máximo: 6 días

                    3. CANCELACIONES
                       1 de 2 citas canceladas (50,0 %)
                       - Paciente enfermo: 1
                    """;
            InformeOperativo informe = new InformeOperativo(DIA, LocalDate.of(2026, 12, 31),
                    List.of(new OcupacionAgenda("11111111H", DIA, "S1", LocalTime.of(9, 0), LocalTime.of(11, 0),
                            4, 1, 25.0)), 4, 1, 25.0, new TiempoEspera(3, 0, 4.3, 2, 6), 2, 1, 50.0,
                    List.of(new MotivoCancelacion("Paciente enfermo", 1)));

            assertEquals(esperado, FormatoInformeOperativo.texto(informe));
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("FI-VL-01 a FI-VL-04: porcentajes con coma y un decimal")
        @CsvSource(delimiter = '|', value = {"FI-VL-01 | 0.0 | 0,0 %", "FI-VL-02 | 33.3 | 33,3 %",
                "FI-VL-03 | 100.0 | 100,0 %", "FI-VL-04 | 66.66 | 66,7 %"})
        void porcentajes(String id, double valor, String texto) {
            assertEquals(texto, FormatoInformeOperativo.porcentaje(valor), id);
        }

        @Test
        @DisplayName("FI-EU-02: un informe sin espera en el JSON (null) se muestra como sin citas")
        void esperaNull() {
            InformeOperativo informe = new InformeOperativo(DIA, DIA, null, 0, 0, 0, null, 0, 0, 0, null);

            String texto = FormatoInformeOperativo.texto(informe);

            assertTrue(texto.contains("No hay citas con la fecha de la solicitud conocida."));
            assertFalse(texto.contains("Sin fecha de solicitud"));
        }
    }

    private static InformeOperativo informe(int agendas, int motivos, boolean conEspera, boolean sinFecha) {
        List<OcupacionAgenda> lista = new ArrayList<>();
        for (int i = 0; i < agendas; i++) {
            lista.add(new OcupacionAgenda("1111111" + i + "H", DIA, "S" + i, LocalTime.of(9, 0),
                    LocalTime.of(10, 0), 2, 1, 50.0));
        }
        List<MotivoCancelacion> listaMotivos = new ArrayList<>();
        for (int i = 0; i < motivos; i++) {
            listaMotivos.add(new MotivoCancelacion("Motivo " + i, 1));
        }
        TiempoEspera espera = new TiempoEspera(conEspera ? 2 : 0, sinFecha ? 2 : 0, conEspera ? 3.5 : 0,
                conEspera ? 2 : 0, conEspera ? 5 : 0);
        return new InformeOperativo(DIA, LocalDate.of(2026, 12, 31), lista, 2 * agendas, agendas,
                agendas == 0 ? 0 : 50.0, espera, 4, motivos, 25.0 * motivos, listaMotivos);
    }
}
