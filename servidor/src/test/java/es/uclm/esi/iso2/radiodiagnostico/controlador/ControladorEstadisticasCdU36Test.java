package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import es.uclm.esi.iso2.radiodiagnostico.estadisticas.Estadisticas;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.ResultadoEstadisticas;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.ServicioEstadisticas;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU36 · ControladorEstadisticas (servidor)")
class ControladorEstadisticasCdU36Test {

    private ServicioEstadisticas servicio;

    @BeforeEach
    void prepararServicio() {
        servicio = mock(ServicioEstadisticas.class);
    }

    @Nested
    @DisplayName("Each use")
    class EachUse {

        @Test
        @DisplayName("CS-EU-02: el servicio es obligatorio")
        void rechazaServicioNulo() {
            org.junit.jupiter.api.Assertions.assertThrows(NullPointerException.class,
                    () -> new ControladorEstadisticas(null));
        }

        @Test
        @DisplayName("CS-EU-03b: devuelve resultado correcto sin avisos")
        void correctoSinAvisos() {
            Estadisticas estadisticas = estadisticas(List.of());
            when(servicio.getEstadisticas()).thenReturn(estadisticas);

            ResultadoEstadisticas resultado = controlador().getEstadisticas();

            assertTrue(resultado.correcto());
            assertEquals("Estadísticas generadas.", resultado.mensaje());
            assertEquals(estadisticas, resultado.estadisticas());
        }

        @Test
        @DisplayName("CS-EU-04: devuelve resultado correcto con avisos")
        void correctoConAvisos() {
            Estadisticas estadisticas = estadisticas(List.of("Aviso de prueba"));
            when(servicio.getEstadisticas()).thenReturn(estadisticas);

            ResultadoEstadisticas resultado = controlador().getEstadisticas();

            assertTrue(resultado.correcto());
            assertEquals("Estadísticas generadas con avisos.", resultado.mensaje());
            assertEquals(estadisticas, resultado.estadisticas());
        }

        @Test
        @DisplayName("CS-EU-03a: avisos null se consideran ausencia de avisos")
        void avisosNulos() {
            Estadisticas estadisticas = estadisticas(null);
            when(servicio.getEstadisticas()).thenReturn(estadisticas);

            assertEquals("Estadísticas generadas.", controlador().getEstadisticas().mensaje());
        }

        @Test
        @DisplayName("CS-EU-05: captura excepción del servicio")
        void excepcionDelServicio() {
            when(servicio.getEstadisticas()).thenThrow(new IllegalStateException("fallo"));

            ResultadoEstadisticas resultado = controlador().getEstadisticas();

            assertFalse(resultado.correcto());
            assertEquals(ControladorEstadisticas.ERROR_ESTADISTICAS, resultado.mensaje());
            assertNull(resultado.estadisticas());
        }

        @Test
        @DisplayName("CS-EU-06: resultado null del servicio se convierte en error")
        void resultadoNuloDelServicio() {
            when(servicio.getEstadisticas()).thenReturn(null);

            ResultadoEstadisticas resultado = controlador().getEstadisticas();

            assertFalse(resultado.correcto());
            assertEquals(ControladorEstadisticas.ERROR_ESTADISTICAS, resultado.mensaje());
            assertNull(resultado.estadisticas());
        }
    }

    @Nested
    @DisplayName("Decision coverage")
    class DecisionCoverage {

        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu36/controlador-servidor.csv",
                delimiter = '|', numLinesToSkip = 1)
        @DisplayName("CS-MC-01..03: mensaje en función de los avisos")
        void mensajeDependeDeAvisos(String id, String tokenAvisos, String mensajeEsperado) {
            List<String> avisos = switch (tokenAvisos) {
                case "NULOS" -> null;
                case "VACIOS" -> List.of();
                default -> List.of("aviso");
            };
            Estadisticas estadisticas = estadisticas(avisos);
            when(servicio.getEstadisticas()).thenReturn(estadisticas);

            ResultadoEstadisticas resultado = controlador().getEstadisticas();

            assertTrue(resultado.correcto(), id);
            assertEquals(mensajeEsperado, resultado.mensaje(), id);
        }
    }

    private ControladorEstadisticas controlador() {
        return new ControladorEstadisticas(servicio);
    }

    private static Estadisticas estadisticas(List<String> avisos) {
        return new Estadisticas(0, 0, 0, java.util.Map.of(), 0, 0, 0, 0, 0,
                List.of(), null, avisos);
    }
}
