package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import es.uclm.esi.iso2.radiodiagnostico.informe.Informe;
import es.uclm.esi.iso2.radiodiagnostico.informe.InformeResumen;
import es.uclm.esi.iso2.radiodiagnostico.informe.ServicioInforme;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.mockito.Mockito;

class ControladorInformeCdU18Test {

    private ServicioInforme servicio;
    private ControladorInforme controlador;

    @BeforeEach
    void preparar() {
        servicio = Mockito.mock(ServicioInforme.class);
        controlador = new ControladorInforme(servicio);
    }

    @Nested
    @DisplayName("Each use")
    class EachUse {

        @Test
        @DisplayName("CS-EU-01: delega listarInformes")
        void delegaListado() {
            List<InformeResumen> esperado =
                    List.of(new InformeResumen(1, "Radiologia",
                            LocalDate.of(2026, 11, 23)));
            when(servicio.listarInformes("87654321B")).thenReturn(esperado);

            assertSame(esperado, controlador.listarInformes("87654321B"));
            verify(servicio).listarInformes("87654321B");
        }

        @Test
        @DisplayName("CS-EU-02: delega obtenerInforme")
        void delegaDetalle() {
            Informe esperado = informeValido();
            when(servicio.obtenerInforme(1)).thenReturn(esperado);

            assertSame(esperado, controlador.obtenerInforme(1));
            verify(servicio).obtenerInforme(1);
        }
    }

    @Nested
    @DisplayName("Conjetura de errores")
    class ConjeturaErrores {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CS-CJ-01: propaga la excepción del servicio")
        @CsvFileSource(resources = "/cdu18/controlador-informe-excepciones.csv",
                numLinesToSkip = 1, encoding = "UTF-8")
        void propagaExcepcion(String caso, String operacion) {
            RuntimeException esperado = new IllegalStateException("fallo");
            if ("LISTAR".equals(operacion)) {
                Mockito.when(servicio.listarInformes("87654321B"))
                        .thenThrow(esperado);
                assertSame(esperado, assertThrows(RuntimeException.class,
                        () -> controlador.listarInformes("87654321B")));
            } else {
                Mockito.when(servicio.obtenerInforme(1)).thenThrow(esperado);
                assertSame(esperado, assertThrows(RuntimeException.class,
                        () -> controlador.obtenerInforme(1)));
            }
        }

        @Test
        @DisplayName("CC-CJ-01: constructor rechaza servicio nulo")
        void rechazaServicioNulo() {
            assertThrows(NullPointerException.class, () -> new ControladorInforme(null));
        }
    }

    private static Informe informeValido() {
        return new Informe("12345678A", "87654321B", "Radiologia", "Motivo",
                "Consulta", "Diagnostico", "", "", false,
                LocalDate.of(2026, 11, 23), "");
    }
}
