package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.*;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaSolicitarPrueba;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class ControladorSolicitarPruebaImplCdU12Test {
    @Nested class EachUse {
        @Test @DisplayName("CLi-EU-01")
        void cargaPruebasEnLaVista() {
            VistaFalsa v = new VistaFalsa(); ClienteFalso c = new ClienteFalso();
            controlador(v, c, Runnable::run).cargarPruebas();
            assertEquals(List.of("TAC"), v.pruebas);
        }

        @Test @DisplayName("CS-EU-01")
        void muestraConfirmacionConIdentificadorYEstado() {
            VistaFalsa v = new VistaFalsa(); ClienteFalso c = new ClienteFalso();
            v.tipo = "TAC"; v.prioridad = "URGENTE";
            controlador(v, c, Runnable::run).solicitar();
            assertEquals(1, c.envios); assertTrue(v.exito.contains("SOL-1")); assertTrue(v.exito.contains("PENDIENTE"));
            assertNull(v.error); assertFalse(v.enviando);
        }

        @Test @DisplayName("CS-EU-02")
        void resultadoRechazadoSeMuestraComoError() {
            VistaFalsa v = new VistaFalsa(); ClienteFalso c = new ClienteFalso(); c.rechazar = true;
            v.tipo = "TAC"; v.prioridad = "URGENTE";
            controlador(v, c, Runnable::run).solicitar();
            assertNull(v.exito); assertEquals("rechazada", v.error); assertFalse(v.enviando);
        }
    }

    @Nested class Pairwise {
        @ParameterizedTest(name = "CS-PW-{index}")
        @CsvFileSource(resources = "/cdu12/controlador-obligatorios.csv", numLinesToSkip = 0)
        void cadaObligatorioSeValidaAntesDeEnviar(String tipo, String prioridad) {
            VistaFalsa v = new VistaFalsa(); ClienteFalso c = new ClienteFalso(); v.tipo = tipo; v.prioridad = prioridad;
            controlador(v, c, Runnable::run).solicitar();
            assertEquals(0, c.envios); assertNotNull(v.error); assertNull(v.exito);
        }
    }

    @ParameterizedTest(name = "CS-CE-03-{index}")
    @NullSource
    @ValueSource(strings = {"", "   "})
    @DisplayName("CS-CE-03: DNI médico ausente o en blanco")
    void dniPacienteObligatorioNoEnviaSolicitud(String dniMedico) {
        VistaFalsa v = new VistaFalsa();
        ClienteFalso c = new ClienteFalso();
        v.dniPaciente = dniMedico;
        v.tipo = "TAC";
        v.prioridad = "URGENTE";

        controlador(v, c, Runnable::run).solicitar();

        assertEquals(0, c.envios);
        assertNotNull(v.error);
        assertNull(v.exito);
        assertFalse(v.enviando);
    }

    @Nested class ErrorGuessing {
        @Test @DisplayName("CLi-PF-01")
        void errorAlCargarSeMuestraSinCatalogo() {
            VistaFalsa v = new VistaFalsa(); ClienteFalso c = new ClienteFalso(); c.fallarCatalogo = true;
            controlador(v, c, Runnable::run).cargarPruebas();
            assertEquals("sin conexión", v.error); assertTrue(v.pruebas.isEmpty());
        }

        @Test @DisplayName("CS-PF-01")
        void comunicacionFallidaNoSeConfirmaYFinalizaEnvio() {
            VistaFalsa v = new VistaFalsa(); ClienteFalso c = new ClienteFalso(); c.fallar = true;
            v.tipo = "TAC"; v.prioridad = "URGENTE";
            controlador(v, c, Runnable::run).solicitar();
            assertNull(v.exito); assertEquals("sin conexión", v.error); assertFalse(v.enviando);
        }

        @Test @DisplayName("CS-PF-02")
        void evitaSolicitudDuplicadaMientrasHayUnaPendiente() {
            VistaFalsa v = new VistaFalsa(); ClienteFalso c = new ClienteFalso(); List<Runnable> cola = new ArrayList<>();
            v.tipo = "TAC"; v.prioridad = "URGENTE";
            var controller = controlador(v, c, cola::add);
            controller.solicitar(); controller.solicitar();
            assertEquals(1, cola.size()); assertEquals(0, c.envios);
            cola.get(0).run(); assertEquals(1, c.envios);
        }
    }

    private static ControladorSolicitarPruebaImpl controlador(VistaFalsa v, ClienteFalso c, java.util.concurrent.Executor e) {
        return new ControladorSolicitarPruebaImpl(v, c, e, Runnable::run);
    }
    private static class VistaFalsa implements VistaSolicitarPrueba {
        String tipo, prioridad, exito, error; String dniMedico = "00000001R"; String dniPaciente = "00000002W"; boolean enviando; List<String> pruebas = List.of();
        public void mostrarPruebas(List<String> p) { pruebas = p; }
        public String obtenerTipoPrueba() { return tipo; }
        public String obtenerPrioridad() { return prioridad; }
        public String obtenerDniMedico() { return dniMedico; }
        public String obtenerDniPaciente() { return dniPaciente; }
        public void establecerEnviando(boolean b) { enviando = b; }
        public void mostrarExito(String s) { exito = s; }
        public void mostrarError(String s) { error = s; }
    }
    private static class ClienteFalso implements ClienteSolicitudes {
        int envios; boolean fallar, rechazar, fallarCatalogo;
        public List<String> obtenerPruebasDisponibles() { if (fallarCatalogo) throw new ErrorComunicacionException("sin conexión", null); return List.of("TAC"); }
        public ResultadoSolicitud solicitar(DatosSolicitudPrueba d) {
            envios++;
            if (fallar) throw new ErrorComunicacionException("sin conexión", null);
            return rechazar ? new ResultadoSolicitud(false, "rechazada", null, null)
                    : new ResultadoSolicitud(true, "Registrada", "SOL-1", "PENDIENTE");
        }
    }
}
