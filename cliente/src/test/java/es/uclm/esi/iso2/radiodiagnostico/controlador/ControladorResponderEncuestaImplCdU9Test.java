package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.encuesta.ClienteEncuestas;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.DatosEncuesta;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.ResultadoEncuesta;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaResponderEncuesta;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU9, unidades CC ({@code enviar}, método crítico del cliente) y CK (constructor) de
 * {@link ControladorResponderEncuestaImpl}. Vista y cliente HTTP son dobles.
 * Diseño: docs/testing/CdU9-diseno-pruebas.md.
 *
 * <p>Entradas: I (cita), D (DNI), A P N F (valoraciones), C (comentario), S (respuesta del servidor).
 * Esperado: lo que muestra la vista. Post.: lo que se envía al servidor y si se limpia el formulario.
 */
@DisplayName("CdU9 · ControladorResponderEncuestaImpl")
class ControladorResponderEncuestaImplCdU9Test {

    @Nested
    @DisplayName("CC · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CC-EU-01 a CC-EU-03: valores válidos combinados")
        @CsvSource(delimiter = '|', value = {
                "CC-EU-01 = CC-DC-01 = CC-MC-01 | I1 D1 V5 V4 V2 V1 C1 S1 | EXITO(Gracias) | servidor=CIT-001;12345678Z;5;4;2;1;'' limpio=1",
                "CC-EU-02 | I2 D2 V1 V2 V4 V5 C2 S1 | EXITO(Gracias) | servidor=CIT-001;12345678Z;1;2;4;5;Muy amables limpio=1",
                "CC-EU-03 | I1 D1 V5 V5 V5 V5 C4 S1 | EXITO(Gracias) | servidor=CIT-001;12345678Z;5;5;5;5;500c limpio=1"})
        void validos(String id, String entradas, String esperado, String post) {
            comprobar(id, entradas, esperado, post);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CC-EU-04 a CC-EU-17: un solo valor inválido o una respuesta alternativa")
        @CsvSource(delimiter = '|', value = {
                "CC-EU-04 = CC-DC-02 | I3 D1 V5 V4 V2 V1 C1 S1 | ERROR(SIN_CITA) | servidor=- limpio=0",
                "CC-EU-05 | I4 D1 V5 V4 V2 V1 C1 S1 | ERROR(SIN_CITA) | servidor=- limpio=0",
                "CC-EU-06 | I5 D1 V5 V4 V2 V1 C1 S1 | ERROR(SIN_CITA) | servidor=- limpio=0",
                "CC-EU-07 = CC-DC-03 | I1 D3 V5 V4 V2 V1 C1 S1 | ERROR(SIN_DNI) | servidor=- limpio=0",
                "CC-EU-08 | I1 D4 V5 V4 V2 V1 C1 S1 | ERROR(SIN_DNI) | servidor=- limpio=0",
                "CC-EU-09 = CC-DC-04 = CC-MC-02 | I1 D1 VN V4 V2 V1 C1 S1 | ERROR(SIN_RESPONDER) | servidor=- limpio=0",
                "CC-EU-10 = CC-MC-03 | I1 D1 V5 VN V2 V1 C1 S1 | ERROR(SIN_RESPONDER) | servidor=- limpio=0",
                "CC-EU-11 = CC-MC-04 | I1 D1 V5 V4 VN V1 C1 S1 | ERROR(SIN_RESPONDER) | servidor=- limpio=0",
                "CC-EU-12 = CC-MC-05 | I1 D1 V5 V4 V2 VN C1 S1 | ERROR(SIN_RESPONDER) | servidor=- limpio=0",
                "CC-EU-13 = CC-DC-05 | I1 D1 V5 V4 V2 V1 C5 S1 | ERROR(COMENTARIO_LARGO) | servidor=- limpio=0",
                "CC-EU-14 = CC-DC-06 | I1 D1 V5 V4 V2 V1 C1 S2 | ERROR(Ya ha respondido la encuesta de la cita CIT-001.) | servidor=CIT-001;12345678Z;5;4;2;1;'' limpio=0",
                "CC-EU-15 = CC-DC-07 | I1 D1 V5 V4 V2 V1 C1 S3 | ERROR(SIN_CONEXION) | servidor=CIT-001;12345678Z;5;4;2;1;'' limpio=0",
                "CC-EU-16 = CC-DC-08 | I1 D1 V5 V4 V2 V1 C1 S4 | ERROR(SIN_CONEXION) | servidor=CIT-001;12345678Z;5;4;2;1;'' limpio=0",
                "CC-EU-17 | I1 D1 V5 V4 V2 V1 C1 S5 | ERROR(SIN_CONEXION) | servidor=CIT-001;12345678Z;5;4;2;1;'' limpio=0"})
        void invalidos(String id, String entradas, String esperado, String post) {
            comprobar(id, entradas, esperado, post);
        }
    }

    @Nested
    @DisplayName("CC · Valores límite y conjetura de errores")
    class Conjetura {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CC-VL-01 y CC-CJ-01 a CC-CJ-04")
        @CsvSource(delimiter = '|', value = {
                "CC-VL-01 | I1 D1 V5 V4 V2 V1 C3 S1 | EXITO(Gracias) | servidor=CIT-001;12345678Z;5;4;2;1;499c limpio=1",
                "CC-CJ-01 | I1 D1 V5 V4 V2 V1 C6 S1 | EXITO(Gracias) | servidor=CIT-001;12345678Z;5;4;2;1;500c+espacios limpio=1",
                "CC-CJ-02 | I1 D1 V5 V4 V2 V1 C1 S6 | ERROR(SIN_CONEXION) | servidor=CIT-001;12345678Z;5;4;2;1;'' limpio=0",
                "CC-CJ-03 | I1 D1 V5 V4 V2 V1 C1 S7 | ERROR(SIN_CONEXION) | servidor=CIT-001;12345678Z;5;4;2;1;'' limpio=0",
                "CC-CJ-04 | I1 D1 V5 V4 V2 V1 C7 S1 | EXITO(Gracias) | servidor=CIT-001;12345678Z;5;4;2;1;null limpio=1"})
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
                    () -> new ControladorResponderEncuestaImpl(null, new ClienteFalso("S1")));
        }

        @Test
        @DisplayName("CK-EU-02: sin cliente")
        void sinCliente() {
            assertThrows(NullPointerException.class,
                    () -> new ControladorResponderEncuestaImpl(new VistaFalsa("I1 D1 V5 V4 V2 V1 C1".split(" ")), null));
        }
    }

    // ------------------------------------------------------------------ intérprete

    static void comprobar(String id, String entradas, String esperado, String post) {
        String[] v = entradas.split(" ");
        VistaFalsa vista = new VistaFalsa(v);
        ClienteFalso cliente = new ClienteFalso(v[7]);
        new ControladorResponderEncuestaImpl(vista, cliente).enviar();
        String esperadoReal = esperado
                .replace("SIN_CITA", ControladorResponderEncuestaImpl.MENSAJE_SIN_CITA)
                .replace("SIN_DNI", ControladorResponderEncuestaImpl.MENSAJE_SIN_DNI)
                .replace("SIN_RESPONDER", ControladorResponderEncuestaImpl.MENSAJE_SIN_RESPONDER)
                .replace("COMENTARIO_LARGO", ControladorResponderEncuestaImpl.MENSAJE_COMENTARIO_LARGO)
                .replace("SIN_CONEXION", ControladorResponderEncuestaImpl.MENSAJE_SIN_CONEXION);
        assertEquals(List.of(esperadoReal), vista.mostrado, id);
        assertEquals(post, "servidor=" + cliente.enviado() + " limpio=" + vista.limpiezas, id + ": Post.");
    }

    /** I1 "CIT-001", I2 " CIT-001 ", I3 "", I4 "  ", I5 null; D1 "12345678Z", D2 " 12345678Z ", D3 "", D4 null;
     *  V1..V5 valoración, VN sin responder; C1 "", C2 "Muy amables", C3 499, C4 500, C5 501,
     *  C6 500 con un espacio a cada lado, C7 null (otra vista podría no dar comentario). */
    static final class VistaFalsa implements VistaResponderEncuesta {
        final String[] v;
        final List<String> mostrado = new ArrayList<>();
        int limpiezas;

        VistaFalsa(String[] v) {
            this.v = v;
        }

        @Override
        public String obtenerIdCita() {
            return switch (v[0]) {
                case "I1" -> "CIT-001";
                case "I2" -> " CIT-001 ";
                case "I3" -> "";
                case "I4" -> "  ";
                default -> null;
            };
        }

        @Override
        public String obtenerDniPaciente() {
            return switch (v[1]) {
                case "D1" -> "12345678Z";
                case "D2" -> " 12345678Z ";
                case "D3" -> "";
                default -> null;
            };
        }

        private static Integer valoracion(String c) {
            return "VN".equals(c) ? null : Integer.valueOf(c.substring(1));
        }

        @Override
        public Integer obtenerAtencion() {
            return valoracion(v[2]);
        }

        @Override
        public Integer obtenerPuntualidad() {
            return valoracion(v[3]);
        }

        @Override
        public Integer obtenerInstalaciones() {
            return valoracion(v[4]);
        }

        @Override
        public Integer obtenerInformacion() {
            return valoracion(v[5]);
        }

        @Override
        public String obtenerComentario() {
            return switch (v[6]) {
                case "C1" -> "";
                case "C2" -> "Muy amables";
                case "C3" -> "c".repeat(499);
                case "C4" -> "c".repeat(500);
                case "C5" -> "c".repeat(501);
                case "C7" -> null;
                default -> " " + "c".repeat(500) + " ";
            };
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

    /** S1 guardada, S2 rechazo con motivo, S3 null, S4 sin conexión, S5 rechazo sin mensaje,
     *  S6 correcto sin mensaje, S7 correcto con mensaje en blanco. */
    static final class ClienteFalso implements ClienteEncuestas {
        final String s;
        DatosEncuesta recibidos;

        ClienteFalso(String s) {
            this.s = s;
        }

        String enviado() {
            if (recibidos == null) {
                return "-";
            }
            String c = recibidos.comentario();
            String comentario = c == null ? "null"
                    : c.isEmpty() ? "''"
                    : c.equals("c".repeat(499)) ? "499c"
                    : c.equals("c".repeat(500)) ? "500c"
                    : c.equals(" " + "c".repeat(500) + " ") ? "500c+espacios" : c;
            return String.join(";", recibidos.idCita(), recibidos.dniPaciente(), "" + recibidos.atencion(),
                    "" + recibidos.puntualidad(), "" + recibidos.instalaciones(), "" + recibidos.informacion(),
                    comentario);
        }

        @Override
        public ResultadoEncuesta responder(DatosEncuesta datos) {
            recibidos = datos;
            return switch (s) {
                case "S1" -> new ResultadoEncuesta(true, "Gracias", "ENC-001");
                case "S2" -> new ResultadoEncuesta(false, "Ya ha respondido la encuesta de la cita CIT-001.", null);
                case "S3" -> null;
                case "S4" -> throw new ErrorComunicacionException("caído", null);
                case "S5" -> new ResultadoEncuesta(false, null, null);
                case "S6" -> new ResultadoEncuesta(true, null, "ENC-001");
                default -> new ResultadoEncuesta(true, " ", "ENC-001");
            };
        }
    }
}
