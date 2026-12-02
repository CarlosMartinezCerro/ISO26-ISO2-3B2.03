package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteReprogramacionCitas;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosReprogramacionCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoReprogramacion;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaReprogramarCita;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ControladorReprogramarCitaImplTest {

    private static final DatosReprogramacionCita DATOS = new DatosReprogramacionCita("CITA-SOL-001",
            LocalDateTime.of(2026, 11, 20, 12, 0), "Avería del equipo");
    private static final List<CitaPaciente> CITAS = List.of(new CitaPaciente("CITA-SOL-001", "SOL-001",
            "FICTICIO-001", "Radiografía", LocalDateTime.of(2026, 11, 18, 9, 30), "SALA-RX-1", "ASIGNADA"));

    private VistaFalsa vista;
    private ClienteFalso cliente;
    private ControladorReprogramarCita controlador;

    @BeforeEach
    void crearControlador() {
        vista = new VistaFalsa();
        cliente = new ClienteFalso();
        controlador = new ControladorReprogramarCitaImpl(vista, cliente);
    }

    @Test
    void muestraLasCitasEncontradas() {
        vista.texto = "FICTICIO-001";

        controlador.buscarCitas();

        assertEquals("FICTICIO-001", cliente.textoRecibido);
        assertEquals(CITAS, vista.citasMostradas);
        assertNull(vista.error);
    }

    @Test
    void busquedaVaciaNoLlamaAlServidor() {
        for (String texto : new String[] {null, " "}) {
            vista.texto = texto;

            controlador.buscarCitas();

            assertNull(cliente.textoRecibido);
            assertEquals(ControladorReprogramarCitaImpl.MENSAJE_BUSQUEDA_VACIA, vista.error);
        }
    }

    @Test
    void busquedaSinResultadosVaciaLaTablaYAvisa() {
        vista.texto = "FICTICIO-999";
        cliente.citas = List.of();

        controlador.buscarCitas();

        assertEquals(List.of(), vista.citasMostradas);
        assertEquals(ControladorReprogramarCitaImpl.MENSAJE_SIN_RESULTADOS, vista.error);
    }

    @Test
    void sinConexionAlBuscarMuestraError() {
        vista.texto = "FICTICIO-001";
        cliente.sinConexion = true;

        controlador.buscarCitas();

        assertEquals(ControladorReprogramarCitaImpl.MENSAJE_SIN_CONEXION, vista.error);
    }

    @Test
    void reprogramacionCorrectaMuestraExitoYRepiteLaUltimaBusqueda() {
        vista.texto = "FICTICIO-001";
        controlador.buscarCitas();
        vista.texto = "otro texto sin buscar";
        vista.citasMostradas = null;
        vista.datos = DATOS;
        cliente.resultado = new ResultadoReprogramacion(true, "Cita reprogramada para el 20/11/2026 12:00.");

        controlador.reprogramarCita();

        assertEquals(DATOS, cliente.datosRecibidos);
        assertEquals("Cita reprogramada para el 20/11/2026 12:00.", vista.exito);
        assertNull(vista.error);
        assertEquals("FICTICIO-001", cliente.textoRecibido);
        assertEquals(CITAS, vista.citasMostradas);
    }

    @Test
    void reprogramacionRechazadaMuestraElMensajeDelServidor() {
        vista.datos = DATOS;
        cliente.resultado = new ResultadoReprogramacion(false, "La sala ya está ocupada.");

        controlador.reprogramarCita();

        assertEquals("La sala ya está ocupada.", vista.error);
        assertNull(vista.exito);
    }

    @Test
    void sinDatosNoLlamaAlServidor() {
        controlador.reprogramarCita();

        assertNull(cliente.datosRecibidos);
        assertEquals(ControladorReprogramarCitaImpl.MENSAJE_DATOS_INCOMPLETOS, vista.error);
    }

    @Test
    void sinConexionAlReprogramarMuestraError() {
        vista.datos = DATOS;
        cliente.sinConexion = true;

        controlador.reprogramarCita();

        assertEquals(ControladorReprogramarCitaImpl.MENSAJE_SIN_CONEXION, vista.error);
        assertNull(vista.exito);
    }

    private static final class VistaFalsa implements VistaReprogramarCita {
        String texto;
        DatosReprogramacionCita datos;
        List<CitaPaciente> citasMostradas;
        String exito;
        String error;

        @Override
        public String obtenerTextoBusqueda() {
            return texto;
        }

        @Override
        public void mostrarCitas(List<CitaPaciente> citas) {
            citasMostradas = citas;
        }

        @Override
        public DatosReprogramacionCita obtenerDatos() {
            return datos;
        }

        @Override
        public void mostrarExito(String mensaje) {
            exito = mensaje;
        }

        @Override
        public void mostrarError(String mensaje) {
            error = mensaje;
        }
    }

    private static final class ClienteFalso implements ClienteReprogramacionCitas {
        boolean sinConexion;
        List<CitaPaciente> citas = CITAS;
        ResultadoReprogramacion resultado;
        String textoRecibido;
        DatosReprogramacionCita datosRecibidos;

        @Override
        public List<CitaPaciente> buscarCitas(String idCitaODni) {
            comprobarConexion();
            textoRecibido = idCitaODni;
            return citas;
        }

        @Override
        public ResultadoReprogramacion reprogramarCita(DatosReprogramacionCita datos) {
            comprobarConexion();
            datosRecibidos = datos;
            return resultado;
        }

        private void comprobarConexion() {
            if (sinConexion) {
                throw new ErrorComunicacionException("Servidor no disponible",
                        new java.io.IOException("Conexión rechazada"));
            }
        }
    }
}
