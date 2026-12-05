package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.ClienteGestionSolicitudes;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ResultadoGestionSolicitudes;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaGestionarSolicitudes;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

class ControladorGestionarSolicitudesImplCdU15Test {
    @Test
    @DisplayName("CC-EU-01")
    void confirmaCancelaYActualizaTrasRespuestaSatisfactoria() {
        VistaFalsa vista = new VistaFalsa();
        ClienteFalso cliente = new ClienteFalso();
        var controlador = new ControladorGestionarSolicitudesImpl(vista, cliente, Runnable::run, Runnable::run);

        controlador.cancelarSolicitud("MED-1", "SOL-1", "PENDIENTE");

        assertEquals(1, cliente.solicitudes);
        assertEquals(1, vista.confirmaciones);
        assertEquals(1, vista.actualizaciones);
        assertEquals("Cancelada", vista.resultado);
        assertFalse(vista.enCurso);
    }

    @Test
    @DisplayName("CC-CdU14-01")
    void admiteEstadoPendienteQueExponeLaConsultaDelCdu14ParaSeguimientos() {
        VistaFalsa vista = new VistaFalsa();
        ClienteFalso cliente = new ClienteFalso();
        var controlador = new ControladorGestionarSolicitudesImpl(vista, cliente, Runnable::run, Runnable::run);

        controlador.cancelarRepeticionSeguimiento("MED-1", "SEG-1", "REP-1", "PENDIENTE");

        assertEquals(1, cliente.repeticiones);
        assertEquals(1, vista.actualizaciones);
        assertEquals("Cancelada", vista.resultado);
    }

    @Test
    @DisplayName("CC-CE-01")
    void noOfreceCancelacionParaEstadosNoPermitidos() {
        VistaFalsa vista = new VistaFalsa();
        ClienteFalso cliente = new ClienteFalso();
        var controlador = new ControladorGestionarSolicitudesImpl(vista, cliente, Runnable::run, Runnable::run);

        controlador.cancelarSolicitud("MED-1", "SOL-1", "CITADA");
        controlador.cancelarRepeticionSeguimiento("MED-1", "SEG-1", "SEG-1-1", "CITADA");

        assertEquals(0, vista.confirmaciones);
        assertEquals(0, cliente.solicitudes + cliente.repeticiones);
        assertEquals(2, vista.errores.size());
    }

    @Test
    @DisplayName("CC-EU-02")
    void cancelarNoActualizaSiElMedicoRechazaLaConfirmacion() {
        VistaFalsa vista = new VistaFalsa();
        vista.confirmar = false;
        ClienteFalso cliente = new ClienteFalso();

        new ControladorGestionarSolicitudesImpl(vista, cliente, Runnable::run, Runnable::run)
                .cancelarRepeticionSeguimiento("MED-1", "SEG-1", "SEG-1-2", "PENDIENTE_CITA");

        assertEquals(1, vista.confirmaciones);
        assertEquals(0, cliente.repeticiones);
        assertEquals(0, vista.actualizaciones);
    }

    @Test
    @DisplayName("CC-EG-01")
    void comunicaFalloSinRefrescarYEvitaEnviosDuplicados() {
        VistaFalsa vista = new VistaFalsa();
        ClienteFalso cliente = new ClienteFalso();
        cliente.fallar = true;
        List<Runnable> cola = new ArrayList<>();
        var controlador = new ControladorGestionarSolicitudesImpl(vista, cliente, cola::add, Runnable::run);

        controlador.cancelarSolicitud("MED-1", "SOL-1", "PENDIENTE");
        controlador.cancelarSolicitud("MED-1", "SOL-1", "PENDIENTE");
        assertEquals(1, cola.size());
        cola.get(0).run();
        assertEquals(1, cliente.solicitudes);
        assertEquals(0, vista.actualizaciones);
        assertEquals("sin conexión", vista.errores.get(0));
        assertFalse(vista.enCurso);
    }

    private static final class VistaFalsa implements VistaGestionarSolicitudes {
        boolean confirmar = true;
        boolean enCurso;
        int confirmaciones;
        int actualizaciones;
        String resultado;
        final List<String> errores = new ArrayList<>();
        public boolean confirmarCancelacion(String mensaje) { confirmaciones++; return confirmar; }
        public void mostrarResultado(String mensaje) { resultado = mensaje; }
        public void mostrarError(String mensaje) { errores.add(mensaje); }
        public void actualizarSolicitudes() { actualizaciones++; }
        public void establecerCancelacionEnCurso(boolean valor) { enCurso = valor; }
    }

    private static final class ClienteFalso implements ClienteGestionSolicitudes {
        int solicitudes;
        int repeticiones;
        boolean fallar;
        public ResultadoGestionSolicitudes cancelarSolicitud(String dni, String id) {
            solicitudes++;
            if (fallar) throw new ErrorComunicacionException("sin conexión", null);
            return new ResultadoGestionSolicitudes(true, "Cancelada");
        }
        public ResultadoGestionSolicitudes cancelarRepeticionSeguimiento(String dni, String id, String rep) {
            repeticiones++;
            return new ResultadoGestionSolicitudes(true, "Cancelada");
        }
    }
}
