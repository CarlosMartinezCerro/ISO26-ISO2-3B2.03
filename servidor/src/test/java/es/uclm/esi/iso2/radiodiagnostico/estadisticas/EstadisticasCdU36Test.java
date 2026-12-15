package es.uclm.esi.iso2.radiodiagnostico.estadisticas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNull;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU36 · DTO Estadisticas del servidor")
class EstadisticasCdU36Test {

    @Nested
    @DisplayName("Each use")
    class EachUse {

        @Test
        @DisplayName("DT-EU-01: las colecciones se copian y quedan inmutables")
        void copiaDefensiva() {
            Map<PrioridadSolicitud, Integer> prioridades = new EnumMap<>(PrioridadSolicitud.class);
            prioridades.put(PrioridadSolicitud.URGENTE, 2);
            List<PuntuacionMedico> medicos = new ArrayList<>(List.of(
                    new PuntuacionMedico("12345678Z", 4.0, 4.0, 4.0, 4.0, 4.0, 1)));
            List<String> avisos = new ArrayList<>(List.of("aviso"));
            Estadisticas resultado = estadisticas(prioridades, medicos, avisos);

            prioridades.put(PrioridadSolicitud.URGENTE, 9);
            medicos.clear();
            avisos.clear();

            assertEquals(2, resultado.solicitudesPorPrioridad().get(PrioridadSolicitud.URGENTE));
            assertEquals(1, resultado.puntuacionesMedicos().size());
            assertEquals(List.of("aviso"), resultado.avisos());
            assertThrows(UnsupportedOperationException.class,
                    () -> resultado.avisos().add("otro"));
        }

        @Test
        @DisplayName("DT-EU-02: una colección null se conserva como null")
        void conservaColeccionesNulas() {
            Estadisticas resultado = estadisticas(null, null, null);

            assertNull(resultado.solicitudesPorPrioridad());
            assertNull(resultado.puntuacionesMedicos());
            assertNull(resultado.avisos());
        }

        @Test
        @DisplayName("DT-EU-03..05: rechaza elementos null en colecciones")
        void rechazaElementosNulos() {
            Map<PrioridadSolicitud, Integer> prioridades = new HashMap<>();
            prioridades.put(PrioridadSolicitud.URGENTE, null);
            assertThrows(NullPointerException.class,
                    () -> estadisticas(prioridades, List.of(), List.of()));

            List<PuntuacionMedico> medicos = new ArrayList<>();
            medicos.add(null);
            assertThrows(NullPointerException.class,
                    () -> estadisticas(Map.of(), medicos, List.of()));

            List<String> avisos = new ArrayList<>();
            avisos.add(null);
            assertThrows(NullPointerException.class,
                    () -> estadisticas(Map.of(), List.of(), avisos));
        }
    }

    @Nested
    @DisplayName("Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu36/dto-estadisticas-pairwise.csv",
                delimiter = '|', numLinesToSkip = 1)
        @DisplayName("DT-PW-01..04: combinaciones de colecciones null o vacías")
        void coleccionesSegunVector(String id, String prioridades, String medicos, String avisos) {
            Estadisticas resultado = estadisticas(
                    "NULL".equals(prioridades) ? null : Map.of(),
                    "NULL".equals(medicos) ? null : List.of(),
                    "NULL".equals(avisos) ? null : List.of());

            assertEquals("NULL".equals(prioridades), resultado.solicitudesPorPrioridad() == null, id);
            assertEquals("NULL".equals(medicos), resultado.puntuacionesMedicos() == null, id);
            assertEquals("NULL".equals(avisos), resultado.avisos() == null, id);
        }
    }

    private static Estadisticas estadisticas(Map<PrioridadSolicitud, Integer> prioridades,
                                              List<PuntuacionMedico> medicos, List<String> avisos) {
        return new Estadisticas(null, null, null, prioridades, null, null, null, null, null,
                medicos, null, avisos);
    }
}
