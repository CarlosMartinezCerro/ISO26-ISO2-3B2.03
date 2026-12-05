package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.cita.SolicitudNoPendienteException;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.DatosCambioPrioridad;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.DatosPrioridadInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ResultadoCambioPrioridad;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ResultadoConsultaPrioridades;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ServicioGestionPrioridades;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudPrueba;
import java.util.List;
import java.util.Objects;

/**
 * Controlador del servidor para el CdU30 · Gestionar prioridades.
 * Recibe las peticiones del cliente, llama al modelo y convierte sus
 * excepciones en respuestas con un mensaje que el cliente puede mostrar.
 * No captura {@link es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudNoEncontradaException} ni los
 * fallos de la base de datos ({@link IllegalStateException}): {@link RutasGestionPrioridades} responde
 * 404 o 500, como hace el CdU14 con el 500.
 */
public class ControladorGestionPrioridades {

    static final String ERROR_CONSULTA =
            "No se han podido consultar las solicitudes pendientes. Inténtelo de nuevo más tarde.";
    static final String ERROR_CAMBIO =
            "No se ha podido cambiar la prioridad. Inténtelo de nuevo más tarde.";

    private final ServicioGestionPrioridades servicio;

    public ControladorGestionPrioridades(ServicioGestionPrioridades servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de gestión de prioridades es obligatorio");
    }

    public ResultadoConsultaPrioridades consultarPendientes(PrioridadSolicitud prioridad) {
        List<SolicitudPrueba> pendientes = servicio.consultarPendientes(prioridad);
        String mensaje = pendientes.isEmpty()
                ? "No hay solicitudes pendientes."
                : pendientes.size() == 1
                        ? "Se ha encontrado 1 solicitud pendiente."
                        : "Se han encontrado " + pendientes.size() + " solicitudes pendientes.";
        return new ResultadoConsultaPrioridades(true, mensaje, pendientes);
    }

    public ResultadoCambioPrioridad cambiarPrioridad(String idSolicitud, DatosCambioPrioridad datos) {
        try {
            SolicitudPrueba solicitud = servicio.cambiarPrioridad(idSolicitud, datos.prioridad(), datos.motivo());
            return new ResultadoCambioPrioridad(true, "Prioridad de la solicitud " + solicitud.id()
                    + " cambiada a " + solicitud.prioridad() + ".");
        } catch (DatosPrioridadInvalidosException | SolicitudNoPendienteException e) {
            return ResultadoCambioPrioridad.error(e.getMessage());
        }
    }
}
