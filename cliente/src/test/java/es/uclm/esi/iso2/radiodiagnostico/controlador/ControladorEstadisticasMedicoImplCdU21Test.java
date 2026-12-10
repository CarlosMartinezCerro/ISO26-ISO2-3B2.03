package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.estadisticas.ClienteEstadisticasMedico;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.EstadisticasSolicitudesMedico;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.ResultadoEstadisticasMedico;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaEstadisticasMedico;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU21, unidades CC ({@code consultar}, método crítico del cliente) y CK (constructores) de
 * {@link ControladorEstadisticasMedicoImpl}. Vista, cliente HTTP y reloj (hoy = 08/12/2026) son dobles.
 * Diseño: docs/testing/CdU21-diseno-pruebas.md.
 *
 * <p>Entradas: M (DNI), D (desde), H (hasta), S (respuesta del servidor). Esperado: lo que muestra la vista.
 * Post.: lo que se envía al servidor ({@code -} si no se llama).
 */
@DisplayName("CdU21 · ControladorEstadisticasMedicoImpl")
class ControladorEstadisticasMedicoImplCdU21Test {

    static final LocalDate HOY = LocalDate.of(2026, 12, 8);
    static final Clock RELOJ = Clock.fixed(HOY.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant(),
            ZoneId.systemDefault());
    static final EstadisticasSolicitudesMedico DATOS = new EstadisticasSolicitudesMedico("00000001R", "2026-11-08",
            "2026-12-08", 5, 1, 3, 1, 3, 8.7, 1, 15, Map.of("TAC", 2), Map.of("Sala 1", 2), 1, 3, 2, 66.7);

    @Nested
    @DisplayName("CC · Each use y valores límite")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CC-EU-01 a CC-EU-15")
        @CsvSource(delimiter = '|', value = {
                "CC-EU-01 = CC-DC-01 = CC-MC-01 | M1 D2 H1 S1 | DATOS(Estadísticas) | 00000001R;2026-11-08;null",
                "CC-EU-02 | M2 D1 H2 S1 | DATOS(Estadísticas) | 00000001R;null;2026-12-08",
                "CC-EU-03 | M1 D2 H4 S2 | DATOS(Sin solicitudes) | 00000001R;2026-11-08;2026-11-28",
                "CC-EU-04 = CC-DC-02 = CC-MC-02 | M3 D2 H1 S1 | ERROR(SIN_DNI) | -",
                "CC-EU-05 = CC-MC-03 | M4 D2 H1 S1 | ERROR(SIN_DNI) | -",
                "CC-EU-06 | M5 D2 H1 S1 | ERROR(SIN_DNI) | -",
                "CC-EU-07 = CC-DC-03 = CC-VL-02 | M1 D2 H3 S1 | ERROR(FIN_FUTURO) | -",
                "CC-EU-08 = CC-DC-04 = CC-VL-04 | M1 D4 H1 S1 | ERROR(PERIODO) | -",
                "CC-EU-09 | M1 D3 H4 S1 | ERROR(PERIODO) | -",
                "CC-EU-10 = CC-DC-05 | M1 D2 H1 S3 | ERROR(El usuario 12345678Z no es un médico.) | 00000001R;2026-11-08;null",
                "CC-EU-11 = CC-DC-06 | M1 D2 H1 S4 | ERROR(SIN_CONEXION) | 00000001R;2026-11-08;null",
                "CC-EU-12 = CC-DC-07 | M1 D2 H1 S5 | ERROR(SIN_CONEXION) | 00000001R;2026-11-08;null",
                "CC-EU-13 | M1 D2 H1 S6 | ERROR(SIN_CONEXION) | 00000001R;2026-11-08;null",
                "CC-EU-14 = CC-DC-08 | M1 D2 H1 S7 | ERROR(SIN_CONEXION) | 00000001R;2026-11-08;null",
                "CC-EU-15 | M1 D2 H1 S8 | ERROR(SIN_CONEXION) | 00000001R;2026-11-08;null",
                "CC-VL-01 | M1 D3 H2 S1 | DATOS(Estadísticas) | 00000001R;2026-12-08;2026-12-08",
                "CC-VL-03 | M1 D3 H1 S1 | DATOS(Estadísticas) | 00000001R;2026-12-08;null"})
        void consultar(String id, String entradas, String esperado, String post) {
            comprobar(id, entradas, esperado, post);
        }
    }

    @Nested
    @DisplayName("CK · Constructores")
    class Constructores {

        @Test
        @DisplayName("CK-EU-01 a CK-EU-03: dependencias null")
        void nulos() {
            VistaFalsa vista = new VistaFalsa("M1 D1 H1".split(" "));
            assertThrows(NullPointerException.class,
                    () -> new ControladorEstadisticasMedicoImpl(null, new ClienteFalso("S1"), RELOJ));
            assertThrows(NullPointerException.class, () -> new ControladorEstadisticasMedicoImpl(vista, null, RELOJ));
            assertThrows(NullPointerException.class,
                    () -> new ControladorEstadisticasMedicoImpl(vista, new ClienteFalso("S1"), null));
        }

        @Test
        @DisplayName("CK-EU-04: con el reloj del sistema")
        void relojDelSistema() {
            VistaFalsa vista = new VistaFalsa("M1 D1 H1".split(" "));
            new ControladorEstadisticasMedicoImpl(vista, new ClienteFalso("S1")).consultar();
            assertEquals(List.of("DATOS(Estadísticas)"), vista.mostrado);
        }
    }

    // ------------------------------------------------------------------ intérprete

    static void comprobar(String id, String entradas, String esperado, String post) {
        String[] v = entradas.split(" ");
        VistaFalsa vista = new VistaFalsa(v);
        ClienteFalso cliente = new ClienteFalso(v[3]);
        new ControladorEstadisticasMedicoImpl(vista, cliente, RELOJ).consultar();
        String real = esperado.replace("SIN_DNI", ControladorEstadisticasMedicoImpl.MENSAJE_SIN_DNI)
                .replace("FIN_FUTURO", ControladorEstadisticasMedicoImpl.MENSAJE_FIN_FUTURO)
                .replace("PERIODO", ControladorEstadisticasMedicoImpl.MENSAJE_PERIODO)
                .replace("SIN_CONEXION", ControladorEstadisticasMedicoImpl.MENSAJE_SIN_CONEXION);
        assertEquals(List.of(real), vista.mostrado, id);
        assertEquals(post, cliente.recibido == null ? "-" : cliente.recibido, id + ": Post.");
    }

    /** M1 "00000001R", M2 " 00000001R ", M3 "", M4 null, M5 "  "; D1 null, D2 08/11, D3 hoy, D4 hoy+1;
     *  H1 null, H2 hoy, H3 hoy+1, H4 28/11. */
    static final class VistaFalsa implements VistaEstadisticasMedico {
        final String[] v;
        final List<String> mostrado = new ArrayList<>();

        VistaFalsa(String[] v) {
            this.v = v;
        }

        @Override
        public String obtenerDniMedico() {
            return switch (v[0]) {
                case "M1" -> "00000001R";
                case "M2" -> " 00000001R ";
                case "M3" -> "";
                case "M4" -> null;
                default -> "  ";
            };
        }

        @Override
        public LocalDate obtenerDesde() {
            return switch (v[1]) {
                case "D2" -> LocalDate.of(2026, 11, 8);
                case "D3" -> HOY;
                case "D4" -> HOY.plusDays(1);
                default -> null;
            };
        }

        @Override
        public LocalDate obtenerHasta() {
            return switch (v[2]) {
                case "H2" -> HOY;
                case "H3" -> HOY.plusDays(1);
                case "H4" -> LocalDate.of(2026, 11, 28);
                default -> null;
            };
        }

        @Override
        public void mostrarEstadisticas(String mensaje, EstadisticasSolicitudesMedico estadisticas) {
            mostrado.add("DATOS(" + mensaje + ")");
        }

        @Override
        public void mostrarError(String mensaje) {
            mostrado.add("ERROR(" + mensaje + ")");
        }
    }

    /** S1 con datos, S2 sin solicitudes, S3 rechazo con motivo, S4 null, S5 sin conexión, S6 rechazo sin mensaje,
     *  S7 correcto sin estadísticas, S8 correcto con mensaje en blanco. */
    static final class ClienteFalso implements ClienteEstadisticasMedico {
        final String s;
        String recibido;

        ClienteFalso(String s) {
            this.s = s;
        }

        @Override
        public ResultadoEstadisticasMedico consultar(String dniMedico, LocalDate desde, LocalDate hasta) {
            recibido = dniMedico + ";" + desde + ";" + hasta;
            return switch (s) {
                case "S1" -> new ResultadoEstadisticasMedico(true, "Estadísticas", DATOS);
                case "S2" -> new ResultadoEstadisticasMedico(true, "Sin solicitudes", DATOS);
                case "S3" -> new ResultadoEstadisticasMedico(false, "El usuario 12345678Z no es un médico.", null);
                case "S4" -> null;
                case "S5" -> throw new ErrorComunicacionException("caído", null);
                case "S6" -> new ResultadoEstadisticasMedico(false, null, null);
                case "S7" -> new ResultadoEstadisticasMedico(true, "Estadísticas", null);
                default -> new ResultadoEstadisticasMedico(true, " ", DATOS);
            };
        }
    }
}
