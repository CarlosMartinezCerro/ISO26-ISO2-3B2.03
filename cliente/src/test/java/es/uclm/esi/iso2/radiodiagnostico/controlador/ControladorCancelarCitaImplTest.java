package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteCancelacionCitas;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosCancelacionCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoCancelacion;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaCancelarCita;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ControladorCancelarCitaImplTest {

    private static final DatosCancelacionCita DATOS =
            new DatosCancelacionCita("CITA-SOL-001", "Avería del equipo");

    private VistaFalsa vista;
    private ClienteFalso cliente;
    private ControladorCancelarCita controlador;

    @BeforeEach
    void crearControlador() {
        vista = new VistaFalsa();
        cliente = new ClienteFalso();
        controlador = new ControladorCancelarCitaImpl(vista, cliente);
    }

    @Test
    void cancelacionCorrectaMuestraExitoYLimpia() {
        vista.datos = DATOS;
        cliente.resultado = new ResultadoCancelacion(true, "Cita cancelada.");

        controlador.cancelarCita();

        assertEquals(DATOS, cliente.datosRecibidos);
        assertEquals("Cita cancelada.", vista.exito);
        assertTrue(vista.limpiada);
        assertNull(vista.error);
    }

    @Test
    void cancelacionRechazadaMuestraElMensajeDelServidorSinLimpiar() {
        vista.datos = DATOS;
        cliente.resultado = new ResultadoCancelacion(false, "La cita CITA-SOL-001 ya está cancelada.");

        controlador.cancelarCita();

        assertEquals("La cita CITA-SOL-001 ya está cancelada.", vista.error);
        assertFalse(vista.limpiada);
    }

    @Test
    void siElUsuarioNoConfirmaNoSeLlamaAlServidor() {
        vista.datos = DATOS;
        vista.confirma = false;

        controlador.cancelarCita();

        assertNull(cliente.datosRecibidos);
        assertNull(vista.error);
        assertNull(vista.exito);
    }

    @Test
    void sinDatosNoLlamaAlServidor() {
        vista.datos = null;

        controlador.cancelarCita();

        assertNull(cliente.datosRecibidos);
        assertEquals(ControladorCancelarCitaImpl.MENSAJE_DATOS_INCOMPLETOS, vista.error);
    }

    @Test
    void sinConexionMuestraError() {
        vista.datos = DATOS;
        cliente.sinConexion = true;

        controlador.cancelarCita();

        assertEquals(ControladorCancelarCitaImpl.MENSAJE_SIN_CONEXION, vista.error);
        assertNull(vista.exito);
    }

    @Test
    void respuestaVaciaSeTrataComoSinConexion() {
        vista.datos = DATOS;
        cliente.resultado = null;

        controlador.cancelarCita();

        assertEquals(ControladorCancelarCitaImpl.MENSAJE_SIN_CONEXION, vista.error);
    }

    private static final class VistaFalsa implements VistaCancelarCita {
        DatosCancelacionCita datos;
        boolean confirma = true;
        boolean limpiada;
        String exito;
        String error;

        @Override
        public DatosCancelacionCita obtenerDatos() {
            return datos;
        }

        @Override
        public boolean confirmarCancelacion(String idCita) {
            return confirma;
        }

        @Override
        public void mostrarExito(String mensaje) {
            exito = mensaje;
        }

        @Override
        public void mostrarError(String mensaje) {
            error = mensaje;
        }

        @Override
        public void limpiar() {
            limpiada = true;
        }
    }

    private static final class ClienteFalso implements ClienteCancelacionCitas {
        boolean sinConexion;
        ResultadoCancelacion resultado;
        DatosCancelacionCita datosRecibidos;

        @Override
        public ResultadoCancelacion cancelarCita(DatosCancelacionCita datos) {
            if (sinConexion) {
                throw new ErrorComunicacionException("Servidor no disponible",
                        new java.io.IOException("Conexión rechazada"));
            }
            datosRecibidos = datos;
            return resultado;
        }
    }
}
