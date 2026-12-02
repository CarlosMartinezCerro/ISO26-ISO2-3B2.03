package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import es.uclm.esi.iso2.radiodiagnostico.informe.DatosInformeInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.informe.DniPacienteInvalidoException;
import es.uclm.esi.iso2.radiodiagnostico.informe.HistorialClinicoNoDisponibleException;
import es.uclm.esi.iso2.radiodiagnostico.informe.Informe;
import es.uclm.esi.iso2.radiodiagnostico.informe.ServicioInforme;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.mockito.Mockito;

class ControladorInformeCdU16Test {

    private ServicioInforme servicio;
    private ControladorInforme controlador;
    private Informe informe;

    @BeforeEach
    void preparar() {
        servicio = Mockito.mock(ServicioInforme.class);
        controlador = new ControladorInforme(servicio);
        informe = new Informe("12345678A", "87654321B", "Radiologia", "Motivo",
                "Consulta", "Diagnostico", "", "", false,
                LocalDate.of(2025, 3, 1), "");
    }

    @Nested
    @DisplayName("Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CS-E: delega cada operación con el informe recibido")
        @CsvFileSource(resources = "/cdu16/controlador-informe.csv",
                numLinesToSkip = 1, encoding = "UTF-8")
        void delegaOperacion(String caso, String operacion, String entrada) {
            Informe dato = "NULL".equals(entrada) ? null : informe;
            Informe esperado = "NULL".equals(entrada) ? null : informe.conId(8);
            if ("CREAR".equals(operacion)) {
                when(servicio.crearInforme(dato)).thenReturn(esperado);
                assertSame(esperado, controlador.crearInforme(dato));
                verify(servicio).crearInforme(dato);
            } else {
                when(servicio.obtenerAntecedentes(dato)).thenReturn(esperado);
                assertSame(esperado, controlador.obtenerAntecedentes(dato));
                verify(servicio).obtenerAntecedentes(dato);
            }
        }
    }

    @Nested
    @DisplayName("Pairwise")
    class Pairwise {
    }

    @Nested
    @DisplayName("Valores límite")
    class ValoresLimite {
    }

    @Nested
    @DisplayName("Conjetura de errores")
    class ConjeturaErrores {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CS-EX: propaga excepciones de las operaciones")
        @CsvFileSource(resources = "/cdu16/controlador-informe-excepciones.csv",
                numLinesToSkip = 1, encoding = "UTF-8")
        void propagaExcepcion(String caso, String operacion, String tipo) {
            RuntimeException esperada = switch (tipo) {
                case "DNI" -> new DniPacienteInvalidoException("dni inválido");
                case "HISTORIAL" ->
                    new HistorialClinicoNoDisponibleException("historial no disponible");
                default -> new DatosInformeInvalidosException("datos inválidos");
            };
            if ("CREAR".equals(operacion)) {
                Mockito.doThrow(esperada).when(servicio).crearInforme(informe);
                assertSame(esperada, assertThrows(RuntimeException.class,
                        () -> controlador.crearInforme(informe)));
            } else {
                Mockito.doThrow(esperada).when(servicio).obtenerAntecedentes(informe);
                assertSame(esperada, assertThrows(RuntimeException.class,
                        () -> controlador.obtenerAntecedentes(informe)));
            }
        }
    }
}
