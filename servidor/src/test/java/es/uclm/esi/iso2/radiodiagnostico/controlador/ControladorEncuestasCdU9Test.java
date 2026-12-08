package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.DatosEncuesta;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.DatosEncuestaInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.Encuesta;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.EncuestaNoDisponibleException;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.EncuestaYaRespondidaException;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.ResultadoEncuesta;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.ServicioEncuestas;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU9, unidades CE ({@code responder}) y CK (constructor) de {@link ControladorEncuestas}. El servicio es un
 * doble que responde según V. Diseño: docs/testing/CdU9-diseno-pruebas.md.
 */
@DisplayName("CdU9 · ControladorEncuestas")
class ControladorEncuestasCdU9Test {

    static final DatosEncuesta DATOS = new DatosEncuesta("12345678Z", 5, 4, 3, 2, "Bien");

    @ParameterizedTest(name = "{0}")
    @DisplayName("CE-EU-01 a CE-EU-08")
    @CsvSource(delimiter = '|', value = {
            "CE-EU-01 | V1 | true | Gracias por responder la encuesta de la cita CIT-001 (ENC-007). | ENC-007",
            "CE-EU-02 | V2 | false | Responda a la pregunta de puntualidad. | ''",
            "CE-EU-03 | V3 | false | No existe la cita CIT-001 para este paciente. | ''",
            "CE-EU-04 | V4 | false | Solo se puede responder la encuesta de una prueba ya realizada. | ''",
            "CE-EU-05 | V5 | false | Ya ha respondido la encuesta de la cita CIT-001. | ''",
            "CE-EU-06 | V6 | false | " + ControladorEncuestas.ERROR_INTERNO + " | ''",
            "CE-EU-07 | V7 | false | " + ControladorEncuestas.ERROR_INTERNO + " | ''"})
    void responder(String id, String v, boolean correcto, String mensaje, String idEncuesta) {
        ServicioFalso servicio = new ServicioFalso(v);
        ResultadoEncuesta r = new ControladorEncuestas(servicio).responder("CIT-001", DATOS);
        assertEquals(new ResultadoEncuesta(correcto, mensaje, idEncuesta.isEmpty() ? null : idEncuesta), r, id);
        assertEquals("CIT-001", servicio.idCita, id + ": pasa la cita tal cual");
        assertSame(DATOS, servicio.datos, id + ": pasa los datos tal cual");
    }

    @Test
    @DisplayName("CK-EU-01: sin servicio")
    void sinServicio() {
        assertThrows(NullPointerException.class, () -> new ControladorEncuestas(null));
    }

    /** V1 guarda ENC-007, V2..V5 cada error del caso de uso, V6 ISE, V7 otra RuntimeException. */
    static final class ServicioFalso implements ServicioEncuestas {
        private final String v;
        String idCita;
        DatosEncuesta datos;

        ServicioFalso(String v) {
            this.v = v;
        }

        @Override
        public Encuesta responder(String idCita, DatosEncuesta datos) {
            this.idCita = idCita;
            this.datos = datos;
            return switch (v) {
                case "V1" -> new Encuesta("ENC-007", "CIT-001", "12345678Z", 5, 4, 3, 2, "Bien",
                        LocalDateTime.of(2026, 12, 6, 10, 0));
                case "V2" -> throw new DatosEncuestaInvalidosException("Responda a la pregunta de puntualidad.");
                case "V3" -> throw new CitaNoEncontradaException("No existe la cita CIT-001 para este paciente.");
                case "V4" -> throw new EncuestaNoDisponibleException(
                        "Solo se puede responder la encuesta de una prueba ya realizada.");
                case "V5" -> throw new EncuestaYaRespondidaException("Ya ha respondido la encuesta de la cita CIT-001.");
                case "V6" -> throw new IllegalStateException("BD");
                default -> throw new IllegalArgumentException("no previsto");
            };
        }

        @Override
        public java.util.List<es.uclm.esi.iso2.radiodiagnostico.estadisticas.PuntuacionMedico>
                getPuntuacionesMedicos() {
            throw new UnsupportedOperationException();
        }

        @Override
        public es.uclm.esi.iso2.radiodiagnostico.estadisticas.PuntuacionMedia getPuntuacionMedia() {
            throw new UnsupportedOperationException();
        }
    }
}
