package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.estadisticas.DatosEstadisticasInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.EstadisticasSolicitudesMedico;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.ResultadoEstadisticasMedico;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.ServicioEstadisticasMedico;
import es.uclm.esi.iso2.radiodiagnostico.prueba.UsuarioNoMedicoException;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU21, unidades CE ({@code consultar}) y CK (constructor) de {@link ControladorEstadisticasMedico}. El
 * servicio es un doble que responde según V. Diseño: docs/testing/CdU21-diseno-pruebas.md.
 */
@DisplayName("CdU21 · ControladorEstadisticasMedico")
class ControladorEstadisticasMedicoCdU21Test {

    static final LocalDate DESDE = LocalDate.of(2026, 11, 8);
    static final LocalDate HASTA = LocalDate.of(2026, 11, 28);

    static EstadisticasSolicitudesMedico estadisticas(int solicitudes) {
        return new EstadisticasSolicitudesMedico("00000001R", DESDE, HASTA, solicitudes, 0, solicitudes, 0, 0, null,
                null, null, Map.of(), Map.of(), 0, 0, 0, null);
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("CE-EU-01 a CE-EU-06")
    @CsvSource(delimiter = '|', value = {
            "CE-EU-01 = CE-DC-01 | V1 | true | " + ControladorEstadisticasMedico.CORRECTO + " | true",
            "CE-EU-02 = CE-DC-02 | V2 | true | " + ControladorEstadisticasMedico.SIN_SOLICITUDES + " | true",
            "CE-EU-03 | V3 | false | La fecha de fin no puede ser posterior a hoy. | false",
            "CE-EU-04 | V4 | false | El usuario 12345678Z no es un médico. | false",
            "CE-EU-05 | V5 | false | " + ControladorEstadisticasMedico.ERROR_INTERNO + " | false",
            "CE-EU-06 | V6 | false | " + ControladorEstadisticasMedico.ERROR_INTERNO + " | false"})
    void consultar(String id, String v, boolean correcto, String mensaje, boolean conEstadisticas) {
        ServicioFalso servicio = new ServicioFalso(v);
        ResultadoEstadisticasMedico r = new ControladorEstadisticasMedico(servicio).consultar("00000001R", DESDE, HASTA);
        assertEquals(correcto, r.correcto(), id);
        assertEquals(mensaje, r.mensaje(), id);
        if (conEstadisticas) {
            assertSame(servicio.devuelto, r.estadisticas(), id);
        } else {
            assertEquals(null, r.estadisticas(), id);
        }
        assertEquals("00000001R " + DESDE + " " + HASTA, servicio.recibido, id + ": pasa los datos tal cual");
    }

    @Test
    @DisplayName("CK-EU-01: sin servicio")
    void sinServicio() {
        assertThrows(NullPointerException.class, () -> new ControladorEstadisticasMedico(null));
    }

    /** V1 con solicitudes, V2 sin solicitudes, V3 NI, V4 no médico, V5 ISE, V6 otra RuntimeException. */
    static final class ServicioFalso implements ServicioEstadisticasMedico {
        private final String v;
        String recibido;
        EstadisticasSolicitudesMedico devuelto;

        ServicioFalso(String v) {
            this.v = v;
        }

        @Override
        public EstadisticasSolicitudesMedico consultar(String dniMedico, LocalDate desde, LocalDate hasta) {
            recibido = dniMedico + " " + desde + " " + hasta;
            devuelto = switch (v) {
                case "V1" -> estadisticas(3);
                case "V2" -> estadisticas(0);
                case "V3" -> throw new DatosEstadisticasInvalidosException("La fecha de fin no puede ser posterior a hoy.");
                case "V4" -> throw new UsuarioNoMedicoException("El usuario 12345678Z no es un médico.");
                case "V5" -> throw new IllegalStateException("BD");
                default -> throw new IllegalArgumentException("no previsto");
            };
            return devuelto;
        }
    }
}
