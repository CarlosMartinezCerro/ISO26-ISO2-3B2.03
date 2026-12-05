package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.notificacion.ClienteNotificacionInforme;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.ResultadoNotificacion;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaNotificarInforme;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU7, unidades CC ({@code notificar}, método crítico del cliente) y CK (constructor) de
 * {@link ControladorNotificarInformeImpl}. Vista y cliente HTTP son dobles.
 * Diseño: docs/testing/CdU7-diseno-pruebas.md.
 *
 * <p>Entradas: T (texto del informe), K (canal), S (respuesta del servidor). Esperado: lo que muestra la vista
 * ({@code EXITO(...)} / {@code ERROR(...)}). Post.: llamadas al servidor y si se ha limpiado el formulario.
 */
@DisplayName("CdU7 · ControladorNotificarInformeImpl")
class ControladorNotificarInformeImplCdU7Test {

    private static final String SIN_INFORME = ControladorNotificarInformeImpl.MENSAJE_SIN_INFORME;
    private static final String INVALIDO = ControladorNotificarInformeImpl.MENSAJE_INFORME_INVALIDO;
    private static final String SIN_CANAL = ControladorNotificarInformeImpl.MENSAJE_SIN_CANAL;
    private static final String SIN_CONEXION = ControladorNotificarInformeImpl.MENSAJE_SIN_CONEXION;

    @Nested
    @DisplayName("CC · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CC-EU-01 a CC-EU-04: valores válidos combinados")
        @CsvSource(delimiter = '|', value = {
                "CC-EU-01 = CC-DC-01 | T1 K1 S1 | EXITO(Avisado) | servidor=1(7,SMS) limpio=1",
                "CC-EU-02 | T2 K2 S1 | EXITO(Avisado) | servidor=1(7,APLICACION) limpio=1",
                "CC-EU-03 | T3 K1 S1 | EXITO(Avisado) | servidor=1(1,SMS) limpio=1",
                "CC-EU-04 | T4 K2 S1 | EXITO(Avisado) | servidor=1(9223372036854775807,APLICACION) limpio=1"})
        void validos(String id, String entradas, String esperado, String post) {
            comprobar(id, entradas, esperado, post);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CC-EU-05 a CC-EU-17: un solo valor inválido o alternativo")
        @CsvSource(delimiter = '|', value = {
                "CC-EU-05 = CC-DC-02 | T7 K1 S1 | ERROR(" + "SIN_INFORME" + ") | servidor=0 limpio=0",
                "CC-EU-06 | T8 K1 S1 | ERROR(SIN_INFORME) | servidor=0 limpio=0",
                "CC-EU-07 = CC-DC-03 | T9 K1 S1 | ERROR(INVALIDO) | servidor=0 limpio=0",
                "CC-EU-08 | T10 K1 S1 | ERROR(INVALIDO) | servidor=0 limpio=0",
                "CC-EU-09 | T11 K1 S1 | ERROR(INVALIDO) | servidor=0 limpio=0",
                "CC-EU-10 = CC-DC-04 | T5 K1 S1 | ERROR(INVALIDO) | servidor=0 limpio=0",
                "CC-EU-11 | T6 K1 S1 | ERROR(INVALIDO) | servidor=0 limpio=0",
                "CC-EU-12 = CC-DC-05 | T1 K3 S1 | ERROR(SIN_CANAL) | servidor=0 limpio=0",
                "CC-EU-13 = CC-DC-06 | T1 K1 S2 | ERROR(No existe o no es valido el informe con id 7.) | servidor=1(7,SMS) limpio=0",
                "CC-EU-14 = CC-DC-07 | T1 K1 S3 | ERROR(SIN_CONEXION) | servidor=1(7,SMS) limpio=0",
                "CC-EU-15 = CC-DC-08 | T1 K1 S4 | ERROR(SIN_CONEXION) | servidor=1(7,SMS) limpio=0",
                "CC-EU-16 | T1 K1 S5 | ERROR(SIN_CONEXION) | servidor=1(7,SMS) limpio=0",
                "CC-EU-17 | T1 K1 S6 | ERROR(SIN_CONEXION) | servidor=1(7,SMS) limpio=0"})
        void invalidos(String id, String entradas, String esperado, String post) {
            comprobar(id, entradas, esperado, post);
        }
    }

    @Nested
    @DisplayName("CC · Conjetura de errores")
    class Conjetura {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CC-CJ-01 a CC-CJ-03")
        @CsvSource(delimiter = '|', value = {
                "CC-CJ-01 | T12 K1 S1 | EXITO(Avisado) | servidor=1(7,SMS) limpio=1",
                "CC-CJ-02 | T13 K1 S1 | ERROR(INVALIDO) | servidor=0 limpio=0",
                "CC-CJ-03 | T1 K1 S7 | ERROR(SIN_CONEXION) | servidor=1(7,SMS) limpio=0"})
        void conjetura(String id, String entradas, String esperado, String post) {
            comprobar(id, entradas, esperado, post);
        }
    }

    @Nested
    @DisplayName("CK · Constructor")
    class Constructor {

        @Test
        @DisplayName("CK-EU-01: sin vista")
        void sinVista() {
            assertThrows(NullPointerException.class,
                    () -> new ControladorNotificarInformeImpl(null, new ClienteFalso("S1")));
        }

        @Test
        @DisplayName("CK-EU-02: sin cliente")
        void sinCliente() {
            assertThrows(NullPointerException.class,
                    () -> new ControladorNotificarInformeImpl(new VistaFalsa("T1", "K1"), null));
        }
    }

    // ------------------------------------------------------------------ intérprete

    static void comprobar(String id, String entradas, String esperado, String post) {
        String[] v = entradas.split(" ");
        VistaFalsa vista = new VistaFalsa(v[0], v[1]);
        ClienteFalso cliente = new ClienteFalso(v[2]);
        new ControladorNotificarInformeImpl(vista, cliente).notificar();
        String esperadoReal = esperado.replace("SIN_INFORME", SIN_INFORME).replace("INVALIDO", INVALIDO)
                .replace("SIN_CANAL", SIN_CANAL).replace("SIN_CONEXION", SIN_CONEXION);
        assertEquals(List.of(esperadoReal), vista.mostrado, id);
        String llamadas = cliente.llamadas.isEmpty() ? "servidor=0" : "servidor=" + cliente.llamadas.size()
                + "(" + String.join(";", cliente.llamadas) + ")";
        assertEquals(post, llamadas + " limpio=" + vista.limpiezas, id + ": Post.");
    }

    /** T1 "7", T2 " 7 ", T3 "1", T4 Long.MAX, T5 "0", T6 "-1", T7 "", T8 null, T9 "abc", T10 Long.MAX+1,
     * T11 "7.5", T12 "+7", T13 "7 7". K1 SMS, K2 APLICACION, K3 null. */
    static final class VistaFalsa implements VistaNotificarInforme {
        final String texto;
        final String canal;
        final List<String> mostrado = new ArrayList<>();
        int limpiezas;

        VistaFalsa(String t, String k) {
            texto = switch (t) {
                case "T1" -> "7";
                case "T2" -> " 7 ";
                case "T3" -> "1";
                case "T4" -> "9223372036854775807";
                case "T5" -> "0";
                case "T6" -> "-1";
                case "T7" -> "";
                case "T8" -> null;
                case "T9" -> "abc";
                case "T10" -> "9223372036854775808";
                case "T11" -> "7.5";
                case "T12" -> "+7";
                default -> "7 7";
            };
            canal = switch (k) {
                case "K1" -> "SMS";
                case "K2" -> "APLICACION";
                default -> null;
            };
        }

        @Override
        public String obtenerIdInforme() {
            return texto;
        }

        @Override
        public String obtenerCanal() {
            return canal;
        }

        @Override
        public void mostrarExito(String mensaje) {
            mostrado.add("EXITO(" + mensaje + ")");
        }

        @Override
        public void mostrarError(String mensaje) {
            mostrado.add("ERROR(" + mensaje + ")");
        }

        @Override
        public void limpiar() {
            limpiezas++;
        }
    }

    /** S1 avisado, S2 rechazo, S3 null, S4 sin conexión, S5 rechazo sin mensaje, S6 correcto sin mensaje,
     * S7 correcto con mensaje en blanco. */
    static final class ClienteFalso implements ClienteNotificacionInforme {
        final String s;
        final List<String> llamadas = new ArrayList<>();

        ClienteFalso(String s) {
            this.s = s;
        }

        @Override
        public ResultadoNotificacion notificarInforme(long idInforme, String canal) {
            llamadas.add(idInforme + "," + canal);
            return switch (s) {
                case "S1" -> new ResultadoNotificacion(true, "Avisado", "NOT-001");
                case "S2" -> new ResultadoNotificacion(false,
                        "No existe o no es valido el informe con id " + idInforme + ".", null);
                case "S3" -> null;
                case "S4" -> throw new ErrorComunicacionException("caído", null);
                case "S5" -> new ResultadoNotificacion(false, null, null);
                case "S6" -> new ResultadoNotificacion(true, null, "NOT-001");
                default -> new ResultadoNotificacion(true, " ", "NOT-001");
            };
        }
    }
}
