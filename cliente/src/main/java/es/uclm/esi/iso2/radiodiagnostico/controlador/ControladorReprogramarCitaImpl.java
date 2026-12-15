package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteReprogramacionCitas;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosReprogramacionCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoReprogramacion;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoNotificacionReprogramacion;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaReprogramarCita;
import java.util.List;
import java.util.Objects;

public class ControladorReprogramarCitaImpl implements ControladorReprogramarCita {

    static final String MENSAJE_SIN_CONEXION =
            "No se ha podido conectar con el servidor. Inténtelo de nuevo más tarde.";
    static final String MENSAJE_BUSQUEDA_VACIA = "Indique el código de la cita o el DNI del paciente.";
    static final String MENSAJE_SIN_RESULTADOS = "No se ha encontrado ninguna cita.";
    static final String MENSAJE_DATOS_INCOMPLETOS =
            "Seleccione una cita e indique la nueva fecha, la hora, el motivo y el canal de notificación.";

    private final VistaReprogramarCita vista;
    private final ClienteReprogramacionCitas cliente;

    /** Última búsqueda, para refrescar la tabla tras reprogramar. */
    private String textoBuscado = "";

    public ControladorReprogramarCitaImpl(VistaReprogramarCita vista, ClienteReprogramacionCitas cliente) {
        this.vista = Objects.requireNonNull(vista, "La vista es obligatoria");
        this.cliente = Objects.requireNonNull(cliente, "El cliente es obligatorio");
    }

    @Override
    public void buscarCitas() {
        String texto = vista.obtenerTextoBusqueda();
        if (texto == null || texto.isBlank()) {
            vista.mostrarError(MENSAJE_BUSQUEDA_VACIA);
            return;
        }
        textoBuscado = texto;
        try {
            List<CitaPaciente> citas = buscarEnElServidor(texto);
            vista.mostrarCitas(citas);
            if (citas.isEmpty()) {
                vista.mostrarError(MENSAJE_SIN_RESULTADOS);
            }
        } catch (ErrorComunicacionException e) {
            vista.mostrarError(MENSAJE_SIN_CONEXION);
        }
    }

    @Override
    public void reprogramarCita() {
        DatosReprogramacionCita datos = vista.obtenerDatos();
        if (datos == null || datos.idCita() == null || datos.idCita().isBlank()
                || datos.nuevaFechaHora() == null || datos.motivo() == null || datos.motivo().isBlank()
                || datos.canal() == null) {
            vista.mostrarError(MENSAJE_DATOS_INCOMPLETOS);
            return;
        }
        try {
            ResultadoReprogramacion resultado = cliente.reprogramarCita(datos);
            if (resultado == null) {
                throw sinRespuesta();
            }
            if (resultado.correcto()) {
                if (resultado.estadoNotificacion() == EstadoNotificacionReprogramacion.ENVIADA) {
                    vista.mostrarExito(resultado.mensaje());
                } else if (resultado.estadoNotificacion() == EstadoNotificacionReprogramacion.NO_ENVIADA
                        || resultado.estadoNotificacion() == EstadoNotificacionReprogramacion.NO_CONFIRMADA) {
                    vista.mostrarAviso(resultado.mensaje());
                } else if (resultado.estadoNotificacion() == null) {
                    // Compatibilidad con una respuesta de servidor CdU26 anterior al campo de estado.
                    vista.mostrarExito(resultado.mensaje());
                } else {
                    vista.mostrarError(resultado.mensaje());
                    return;
                }
                vista.mostrarCitas(buscarEnElServidor(textoBuscado));
            } else {
                vista.mostrarError(resultado.mensaje());
            }
        } catch (ErrorComunicacionException e) {
            vista.mostrarError(MENSAJE_SIN_CONEXION);
        }
    }

    /** Una respuesta nula del cliente se trata como un error de conexión (PX-3). */
    private List<CitaPaciente> buscarEnElServidor(String texto) {
        List<CitaPaciente> citas = cliente.buscarCitas(texto);
        if (citas == null) {
            throw sinRespuesta();
        }
        return citas;
    }

    private static ErrorComunicacionException sinRespuesta() {
        return new ErrorComunicacionException("El servidor no ha devuelto ninguna respuesta", null);
    }
}
