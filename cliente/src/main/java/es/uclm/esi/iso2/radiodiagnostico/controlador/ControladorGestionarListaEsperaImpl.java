package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.ClienteListaEspera;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ResultadoSetPrioridad;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ResumenSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaGestionarListaEspera;
import java.util.Objects;

public class ControladorGestionarListaEsperaImpl implements ControladorGestionarListaEspera {

    static final String MENSAJE_SIN_CONEXION =
            "No se ha podido conectar con el servidor. Inténtelo de nuevo más tarde.";
    static final String MENSAJE_SIN_SELECCION = "Seleccione una solicitud y una prioridad.";

    private final VistaGestionarListaEspera vista;
    private final ClienteListaEspera cliente;

    public ControladorGestionarListaEsperaImpl(VistaGestionarListaEspera vista,
                                                ClienteListaEspera cliente) {
        this.vista = Objects.requireNonNull(vista, "La vista es obligatoria");
        this.cliente = Objects.requireNonNull(cliente, "El cliente es obligatorio");
    }

    @Override
    public void cargarSolicitudPendientes() {
        try {
            vista.mostrarSolicitudes(cliente.cargarSolicitudPendientes());
        } catch (ErrorComunicacionException e) {
            vista.mostrarError(MENSAJE_SIN_CONEXION);
        }
    }

    @Override
    public void seleccionarSolicitud(ResumenSolicitud solicitud) {
        vista.mostrarPrioridad(solicitud == null ? null : solicitud.prioridad());
    }

    @Override
    public void setPrioridad() {
        ResumenSolicitud solicitud = vista.obtenerSolicitudSeleccionada();
        PrioridadSolicitud nuevaPrioridad = vista.obtenerPrioridadSeleccionada();
        if (solicitud == null || nuevaPrioridad == null) {
            vista.mostrarError(MENSAJE_SIN_SELECCION);
            return;
        }
        if (solicitud.prioridad() == nuevaPrioridad) {
            return;
        }

        vista.establecerEnviando(true);
        try {
            ResultadoSetPrioridad resultado = cliente.setPrioridad(
                    solicitud.tipo(), solicitud.idSolicitud(), nuevaPrioridad);
            if (resultado == null) {
                vista.mostrarError(MENSAJE_SIN_CONEXION);
            } else if (resultado.correcto()) {
                vista.mostrarExito(resultado.mensaje());
                cargarSolicitudPendientes();
            } else {
                vista.mostrarError(resultado.mensaje());
            }
        } catch (ErrorComunicacionException e) {
            vista.mostrarError(MENSAJE_SIN_CONEXION);
        } finally {
            vista.establecerEnviando(false);
        }
    }
}
