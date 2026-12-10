package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.informeoperativo.ClienteInformesOperativos;
import es.uclm.esi.iso2.radiodiagnostico.informeoperativo.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.informeoperativo.FormatoInformeOperativo;
import es.uclm.esi.iso2.radiodiagnostico.informeoperativo.InformeOperativo;
import es.uclm.esi.iso2.radiodiagnostico.informeoperativo.ResultadoInformeOperativo;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaInformesOperativos;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU32, unidad CG ({@link ControladorGenerarInformeImpl}), con vista y cliente falsos.
 * Diseño: docs/testing/CdU32-diseno-pruebas.md.
 */
@DisplayName("CdU32 · ControladorGenerarInformeImpl")
class ControladorGenerarInformeImplCdU32Test {

    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 31);
    private static final InformeOperativo INFORME =
            new InformeOperativo(DESDE, HASTA, null, 0, 0, 0, null, 0, 0, 0, null);

    private final VistaFalsa vista = new VistaFalsa();
    private final ClienteFalso cliente = new ClienteFalso();
    private final ControladorGenerarInformeImpl controlador = new ControladorGenerarInformeImpl(vista, cliente);

    @ParameterizedTest(name = "{0}")
    @DisplayName("CG-MC-01 a CG-MC-03: falta alguna fecha (desde == null || hasta == null)")
    @CsvSource(delimiter = '|', value = {
            "CG-MC-01 | | 2026-12-31",
            "CG-MC-02 | 2026-12-01 | ",
            "CG-MC-03 | | "})
    void faltanFechas(String id, String desde, String hasta) {
        vista.desde = desde == null ? null : LocalDate.parse(desde);
        vista.hasta = hasta == null ? null : LocalDate.parse(hasta);

        controlador.generar();

        assertEquals(List.of(ControladorGenerarInformeImpl.MENSAJE_SIN_FECHAS), vista.errores, id);
        assertEquals(List.of(), cliente.llamadas, id);
        assertEquals(1, vista.limpiezas, id);
    }

    @Test
    @DisplayName("CG-EU-01 = CG-MC-04: con las dos fechas pide el informe y muestra su texto y el mensaje")
    void correcto() {
        cliente.respuesta = "K1";

        controlador.generar();

        assertEquals(List.of(DESDE + " " + HASTA), cliente.llamadas);
        assertEquals(List.of(FormatoInformeOperativo.texto(INFORME)), vista.textos);
        assertEquals(List.of("Informe generado."), vista.mensajes);
        assertEquals(List.of(), vista.errores);
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("CG-EU-02 a CG-EU-05: el informe no llega")
    @CsvSource({"CG-EU-02, K2, No se pudo.", "CG-EU-03, K5, Sin informe.",
            "CG-EU-04, K3, " + ControladorGenerarInformeImpl.MENSAJE_SIN_CONEXION,
            "CG-EU-05, K4, " + ControladorGenerarInformeImpl.MENSAJE_SIN_CONEXION})
    void sinInforme(String id, String respuesta, String mensaje) {
        cliente.respuesta = respuesta;

        controlador.generar();

        assertEquals(List.of(mensaje), vista.errores, id);
        assertEquals(List.of(), vista.textos, id);
        assertEquals(1, vista.limpiezas, id);
    }

    @Test
    @DisplayName("CG-EU-06: sin vista o sin cliente no se puede crear el controlador")
    void constructores() {
        assertThrows(NullPointerException.class, () -> new ControladorGenerarInformeImpl(null, cliente));
        assertThrows(NullPointerException.class, () -> new ControladorGenerarInformeImpl(vista, null));
    }

    private static final class VistaFalsa implements VistaInformesOperativos {
        LocalDate desde = DESDE;
        LocalDate hasta = HASTA;
        final List<String> textos = new ArrayList<>();
        final List<String> mensajes = new ArrayList<>();
        final List<String> errores = new ArrayList<>();
        int limpiezas;

        @Override
        public LocalDate obtenerDesde() {
            return desde;
        }

        @Override
        public LocalDate obtenerHasta() {
            return hasta;
        }

        @Override
        public void mostrarInforme(String texto, String mensaje) {
            textos.add(texto);
            mensajes.add(mensaje);
        }

        @Override
        public void limpiar() {
            limpiezas++;
        }

        @Override
        public void mostrarError(String mensaje) {
            errores.add(mensaje);
        }
    }

    /** K1 correcta, K2 rechazada, K3 null, K4 sin conexión, K5 correcta pero sin informe. */
    private static final class ClienteFalso implements ClienteInformesOperativos {
        String respuesta = "K1";
        final List<String> llamadas = new ArrayList<>();

        @Override
        public ResultadoInformeOperativo generar(LocalDate desde, LocalDate hasta) {
            llamadas.add(desde + " " + hasta);
            return switch (respuesta) {
                case "K1" -> new ResultadoInformeOperativo(true, "Informe generado.", INFORME);
                case "K2" -> new ResultadoInformeOperativo(false, "No se pudo.", null);
                case "K3" -> null;
                case "K4" -> throw new ErrorComunicacionException("Sin red", null);
                default -> new ResultadoInformeOperativo(true, "Sin informe.", null);
            };
        }
    }
}
