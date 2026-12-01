package es.uclm.esi.iso2.radiodiagnostico.informe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.sistemasexternos.HistorialClinico;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

class ServicioInformeImplCdU18Test {

    private HistorialFalso historial;
    private ServicioInformeImpl servicio;

    @BeforeEach
    void preparar() {
        historial = new HistorialFalso();
        servicio = new ServicioInformeImpl(historial);
    }

    @Nested
    @DisplayName("Each use")
    class EachUse {

        @Test
        @DisplayName("SI-EU-01: devuelve la lista del historial")
        void listaInformes() {
            InformeResumen resumen = new InformeResumen(1, "Radiologia",
                    LocalDate.of(2026, 11, 23));
            historial.informes = List.of(resumen);

            assertSame(historial.informes, servicio.listarInformes("87654321B"));
            assertEquals("87654321B", historial.ultimoDni);
        }

        @Test
        @DisplayName("SI-EU-03: devuelve el informe del historial")
        void obtieneInforme() {
            Informe esperado = informeValido().conId(1);
            historial.informe = esperado;

            assertSame(esperado, servicio.obtenerInforme(1));
            assertEquals(1, historial.ultimoId);
        }
    }

    @Nested
    @DisplayName("Valores límite")
    class ValoresLimite {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SI-EU-02: rechaza DNI nulo, vacío o blanco")
        @CsvFileSource(resources = "/cdu18/servicio-listar.csv",
                numLinesToSkip = 1, encoding = "UTF-8")
        void rechazaDni(String caso, String dni) {
            assertThrows(DniPacienteInvalidoException.class,
                    () -> servicio.listarInformes("NULL".equals(dni) ? null : dni));
            assertEquals(null, historial.ultimoDni);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SI-EU-04: rechaza ID no positivo")
        @CsvFileSource(resources = "/cdu18/servicio-obtener.csv",
                numLinesToSkip = 1, encoding = "UTF-8")
        void rechazaId(String caso, long id) {
            assertThrows(InformeNoEncontradoException.class,
                    () -> servicio.obtenerInforme(id));
            assertEquals(0, historial.llamadasInforme);
        }
    }

    @Nested
    @DisplayName("Conjetura de errores")
    class ConjeturaErrores {

        @Test
        @DisplayName("SI-EU-05: propaga informe no encontrado")
        void propagaInformeNoEncontrado() {
            InformeNoEncontradoException esperado = new InformeNoEncontradoException(99);
            historial.falloInforme = esperado;

            assertSame(esperado, assertThrows(InformeNoEncontradoException.class,
                    () -> servicio.obtenerInforme(99)));
        }

        @Test
        @DisplayName("SI-CJ-01: constructor rechaza historial nulo")
        void rechazaHistorialNulo() {
            assertThrows(NullPointerException.class, () -> new ServicioInformeImpl(null));
        }
    }

    private static Informe informeValido() {
        return new Informe("12345678A", "87654321B", "Radiologia", "Motivo",
                "Consulta", "Diagnostico", "", "", false,
                LocalDate.of(2026, 11, 23), "");
    }

    private static final class HistorialFalso implements HistorialClinico {
        private List<InformeResumen> informes = List.of();
        private Informe informe;
        private RuntimeException falloInforme;
        private String ultimoDni;
        private long ultimoId;
        private int llamadasInforme;

        @Override
        public List<InformeResumen> getInformes(String dniPaciente) {
            ultimoDni = dniPaciente;
            return informes;
        }

        @Override
        public Informe getInforme(long idInforme) {
            llamadasInforme++;
            ultimoId = idInforme;
            if (falloInforme != null) {
                throw falloInforme;
            }
            return informe;
        }

        @Override
        public Informe getAntecedentes(Informe informe) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Informe archivar(Informe informe) {
            throw new UnsupportedOperationException();
        }
    }
}
