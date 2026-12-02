package es.uclm.esi.iso2.radiodiagnostico.sistemasexternos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.informe.Informe;
import es.uclm.esi.iso2.radiodiagnostico.informe.InformeNoEncontradoException;
import es.uclm.esi.iso2.radiodiagnostico.informe.InformeResumen;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

class HistorialClinicoSimuladoCdU18Test {

    @Nested
    @DisplayName("Each use")
    class EachUse {

        @Test
        @DisplayName("HS-EU-01: lista los informes del paciente")
        void listaInformes() {
            List<InformeResumen> informes =
                    new HistorialClinicoSimulado().getInformes("87654321B");

            assertFalse(informes.isEmpty());
        }

        @Test
        @DisplayName("HS-EU-02: obtiene un informe existente")
        void obtieneInforme() {
            Informe informe = new HistorialClinicoSimulado().getInforme(1);

            assertEquals(1, informe.id());
            assertEquals("87654321B", informe.dniPaciente());
        }
    }

    @Nested
    @DisplayName("Valores límite")
    class ValoresLimite {

        @ParameterizedTest(name = "{0}")
        @DisplayName("HS-EU-03: ID no positivo no existe")
        @CsvFileSource(resources = "/cdu18/historial-obtener.csv",
                numLinesToSkip = 1, encoding = "UTF-8")
        void rechazaId(String caso, long id) {
            assertThrows(InformeNoEncontradoException.class,
                    () -> new HistorialClinicoSimulado().getInforme(id));
        }
    }

}
