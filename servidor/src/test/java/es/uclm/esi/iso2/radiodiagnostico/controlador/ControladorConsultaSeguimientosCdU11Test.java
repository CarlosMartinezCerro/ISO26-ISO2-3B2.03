package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.informe.DniPacienteInvalidoException;
import es.uclm.esi.iso2.radiodiagnostico.prueba.ResultadoConsultaSeguimientos;
import es.uclm.esi.iso2.radiodiagnostico.prueba.SeguimientoPeriodico;
import es.uclm.esi.iso2.radiodiagnostico.prueba.ServicioConsultaSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas del controlador del servidor del CdU11 (unidades CS y CC de
 * {@code docs/testing/CdU11-diseno-pruebas.md}, apartado 7.4).
 */
@DisplayName("CdU11 · Controlador del servidor (diseño de pruebas)")
class ControladorConsultaSeguimientosCdU11Test {

    private static final String SIN_SEGUIMIENTOS =
            "El paciente 12345678Z no tiene pruebas de seguimiento periódicas.";
    private static final String UNO = "Se ha encontrado 1 prueba de seguimiento periódica.";
    private static final String DOS = "Se han encontrado 2 pruebas de seguimiento periódicas.";
    private static final String DNI_OBLIGATORIO = "El DNI del paciente es obligatorio.";

    private static final SeguimientoPeriodico SEGUIMIENTO = new SeguimientoPeriodico("SEG-1",
            "12345678Z", "00000001R", "TAC", "Indicación ficticia", PrioridadSolicitud.URGENTE,
            "Cada 2 semanas", LocalDate.of(2027, 1, 31), LocalDate.of(2027, 2, 28), 3, 0,
            LocalDate.of(2027, 1, 31), SeguimientoPeriodico.EN_CURSO, List.of());
    @Nested
    @DisplayName("CS y CC · Each use")
    class EachUse {

        @Test
        @DisplayName("CC-EU-01 y 02 · El servicio es obligatorio")
        void constructor() {
            assertTrue(new ControladorConsultaSeguimientos(servicio("S2"))
                    .consultarSeguimientos("12345678Z").correcto());
            assertThrows(NullPointerException.class, () -> new ControladorConsultaSeguimientos(null));
        }
    }

    @Nested
    @DisplayName("CS y CC · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0} · {1} {2}")
        @CsvSource(delimiter = '|', value = {
            "CS-PW-01 | J1 | S1 | true  | " + SIN_SEGUIMIENTOS + " | 0",
            "CS-PW-02 | J1 | S2 | true  | " + UNO + "              | 1",
            "CS-PW-03 | J1 | S3 | true  | " + DOS + "              | 2",
            "CS-PW-04 | J1 | S4 | false | " + DNI_OBLIGATORIO + "  | 0",
            "CS-PW-05 | J1 | S5 | false | ERROR_INTERNO            | 0",
            "CS-PW-07 | J2 | S1 | true  | " + SIN_SEGUIMIENTOS + " | 0",
            "CS-PW-08 | J2 | S2 | true  | " + UNO + "              | 1",
            "CS-PW-09 | J2 | S3 | true  | " + DOS + "              | 2",
            "CS-PW-10 | J2 | S4 | false | " + DNI_OBLIGATORIO + "  | 0",
            "CS-PW-11 | J2 | S5 | false | ERROR_INTERNO            | 0",
            "CS-PW-14 | J3 | S2 | true  | " + UNO + "              | 1",
            "CS-PW-15 | J3 | S3 | true  | " + DOS + "              | 2",
            "CS-PW-16 | J3 | S4 | false | " + DNI_OBLIGATORIO + "  | 0",
            "CS-PW-17 | J3 | S5 | false | ERROR_INTERNO            | 0"
        })
        @DisplayName("CS · pairwise de DNI y respuesta del servicio")
        void pairwise(String id, String j, String s, boolean correcto, String mensaje, int numero) {
            ResultadoConsultaSeguimientos resultado =
                    new ControladorConsultaSeguimientos(servicio(s)).consultarSeguimientos(dni(j));

            assertEquals(correcto, resultado.correcto());
            assertEquals("ERROR_INTERNO".equals(mensaje)
                    ? ControladorConsultaSeguimientos.ERROR_INTERNO : mensaje, resultado.mensaje());
            assertEquals(numero, resultado.seguimientos().size());
            assertFalse(resultado.mensaje().contains("detalle interno"), "no muestra detalles internos");
        }

        @ParameterizedTest(name = "{0} · {1} S6")
        @CsvSource({"CS-PW-06, J1", "CS-PW-12, J2", "CS-PW-18, J3"})
        @DisplayName("CS · un fallo no previsto del servicio no se oculta")
        void falloNoPrevistoSePropaga(String id, String j) {
            ControladorConsultaSeguimientos controlador = new ControladorConsultaSeguimientos(servicio("S6"));

            assertThrows(NullPointerException.class, () -> controlador.consultarSeguimientos(dni(j)));
        }
    }

    @Nested
    @DisplayName("CS y CC · Posibles fallos")
    class PosiblesFallos {

        @Test
        @DisplayName("CS-PW-13 ⚠ PF-3 · DNI null y sin seguimientos: responde sin el DNI")
        void posibleFalloDniNuloSinSeguimientos() {
            ResultadoConsultaSeguimientos resultado =
                    new ControladorConsultaSeguimientos(servicio("S1")).consultarSeguimientos(null);

            assertTrue(resultado.correcto());
            assertEquals("El paciente no tiene pruebas de seguimiento periódicas.", resultado.mensaje());
            assertTrue(resultado.seguimientos().isEmpty());
        }
    }

    private static String dni(String j) {
        return switch (j) {
            case "J1" -> "12345678Z";
            case "J2" -> " 12345678Z ";
            case "J3" -> null;
            default -> throw new IllegalArgumentException(j);
        };
    }

    private static ServicioConsultaSeguimiento servicio(String s) {
        return dni -> switch (s) {
            case "S1" -> List.of();
            case "S2" -> List.of(SEGUIMIENTO);
            case "S3" -> Collections.nCopies(2, SEGUIMIENTO);
            case "S4" -> throw new DniPacienteInvalidoException(DNI_OBLIGATORIO);
            case "S5" -> throw new IllegalStateException("detalle interno");
            case "S6" -> throw new NullPointerException("fallo no previsto");
            default -> throw new IllegalArgumentException(s);
        };
    }
}
