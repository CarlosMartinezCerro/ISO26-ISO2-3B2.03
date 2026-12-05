package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.informe.DniPacienteInvalidoException;
import es.uclm.esi.iso2.radiodiagnostico.informe.PruebaHistorica;
import es.uclm.esi.iso2.radiodiagnostico.informe.ResultadoHistorialPruebas;
import es.uclm.esi.iso2.radiodiagnostico.informe.ServicioHistorialPruebas;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas del controlador del servidor del CdU10 (unidades CS y CC de
 * {@code docs/testing/CdU10-diseno-pruebas.md}, apartado 7.2).
 */
@DisplayName("CdU10 · Controlador del servidor (diseño de pruebas)")
class ControladorHistorialPruebasCdU10Test {

    private static final String SIN_PRUEBAS = "El paciente 12345678Z no tiene pruebas históricas registradas.";
    private static final String UNA = "Se ha encontrado 1 prueba histórica.";
    private static final String DOS = "Se han encontrado 2 pruebas históricas.";
    private static final String DNI_OBLIGATORIO = "El DNI del paciente es obligatorio.";
    /** Mensaje para el usuario cuando falla la base de datos (SUP-3). */
    private static final String ERROR_INTERNO =
            "No se ha podido consultar el historial de pruebas. Inténtelo de nuevo más tarde.";

    private static final PruebaHistorica PRUEBA = new PruebaHistorica("IMG-001", "12345678Z", "TAC",
            "REALIZADA", "INF-10", "PACS-1", LocalDateTime.of(2026, 5, 10, 10, 0));
    @Nested
    @DisplayName("CS y CC · Each use")
    class EachUse {

        @Test
        @DisplayName("CC-EU-01 y 02 · El servicio es obligatorio")
        void constructor() {
            assertTrue(new ControladorHistorialPruebas(servicio("S2"))
                    .consultarPruebasHistoricas("12345678Z").correcto());
            assertThrows(NullPointerException.class, () -> new ControladorHistorialPruebas(null));
        }
    }

    @Nested
    @DisplayName("CS y CC · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0} · {1} {2}")
        @CsvSource(delimiter = '|', value = {
            "CS-PW-01 | J1 | S1 | true  | " + SIN_PRUEBAS + "     | 0",
            "CS-PW-03 | J1 | S3 | true  | " + DOS + "             | 2",
            "CS-PW-04 | J1 | S4 | false | " + DNI_OBLIGATORIO + " | 0",
            "CS-PW-07 | J2 | S1 | true  | " + SIN_PRUEBAS + "     | 0",
            "CS-PW-09 | J2 | S3 | true  | " + DOS + "             | 2",
            "CS-PW-10 | J2 | S4 | false | " + DNI_OBLIGATORIO + " | 0",
            "CS-PW-15 | J3 | S3 | true  | " + DOS + "             | 2",
            "CS-PW-16 | J3 | S4 | false | " + DNI_OBLIGATORIO + " | 0"
        })
        @DisplayName("CS · pairwise de DNI y respuesta del servicio")
        void pairwise(String id, String j, String s, boolean correcto, String mensaje, int numero) {
            comprobar(j, s, correcto, mensaje, numero);
        }

        @ParameterizedTest(name = "{0} · {1} S6")
        @CsvSource({"CS-PW-06, J1", "CS-PW-12, J2", "CS-PW-18, J3"})
        @DisplayName("CS · un fallo no previsto del servicio no se oculta")
        void falloNoPrevistoSePropaga(String id, String j) {
            ControladorHistorialPruebas controlador = new ControladorHistorialPruebas(servicio("S6"));

            assertThrows(NullPointerException.class, () -> controlador.consultarPruebasHistoricas(dni(j)));
        }
    }

    @Nested
    @DisplayName("CS y CC · Posibles fallos")
    class PosiblesFallos {

        @ParameterizedTest(name = "{0} ⚠ PF-1 · {1} S2")
        @CsvSource({"CS-PW-02, J1", "CS-PW-08, J2", "CS-PW-14, J3"})
        @DisplayName("CS ⚠ PF-1 · Con una sola prueba el mensaje va en singular")
        void posibleFalloSingular(String id, String j) {
            comprobar(j, "S2", true, UNA, 1);
        }

        @ParameterizedTest(name = "{0} ⚠ PF-2 · {1} S5")
        @CsvSource({"CS-PW-05, J1", "CS-PW-11, J2", "CS-PW-17, J3"})
        @DisplayName("CS ⚠ PF-2 · Si falla la base de datos responde con un error sin detalles internos")
        void posibleFalloBaseDeDatos(String id, String j) {
            comprobar(j, "S5", false, ERROR_INTERNO, 0);
        }

        @Test
        @DisplayName("CS-PW-13 ⚠ PF-3 · DNI null y sin pruebas: responde sin el DNI")
        void posibleFalloDniNuloSinPruebas() {
            comprobar("J3", "S1", true, "El paciente no tiene pruebas históricas registradas.", 0);
        }
    }

    private static void comprobar(String j, String s, boolean correcto, String mensaje, int numero) {
        ResultadoHistorialPruebas resultado =
                new ControladorHistorialPruebas(servicio(s)).consultarPruebasHistoricas(dni(j));

        assertEquals(correcto, resultado.correcto());
        assertEquals(mensaje, resultado.mensaje());
        assertEquals(numero, resultado.pruebas().size());
        assertFalse(resultado.mensaje().contains("detalle interno"), "no muestra detalles internos");
    }

    private static String dni(String j) {
        return switch (j) {
            case "J1" -> "12345678Z";
            case "J2" -> " 12345678Z ";
            case "J3" -> null;
            default -> throw new IllegalArgumentException(j);
        };
    }

    private static ServicioHistorialPruebas servicio(String s) {
        return dni -> switch (s) {
            case "S1" -> List.of();
            case "S2" -> List.of(PRUEBA);
            case "S3" -> Collections.nCopies(2, PRUEBA);
            case "S4" -> throw new DniPacienteInvalidoException(DNI_OBLIGATORIO);
            case "S5" -> throw new IllegalStateException("detalle interno");
            case "S6" -> throw new NullPointerException("fallo no previsto");
            default -> throw new IllegalArgumentException(s);
        };
    }
}
