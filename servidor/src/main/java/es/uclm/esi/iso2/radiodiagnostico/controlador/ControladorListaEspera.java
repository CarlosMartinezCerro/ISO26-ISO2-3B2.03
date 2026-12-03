package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.DatosPrioridadInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.DatosSetPrioridad;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ResultadoSetPrioridad;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ResumenSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ServicioListaEspera;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudNoEncontradaException;
import java.util.List;
import java.util.Objects;

public class ControladorListaEspera {

    static final String ERROR_GUARDAR_PRIORIDAD = "No se ha podido guardar la prioridad.";

    private final ServicioListaEspera servicio;

    public ControladorListaEspera(ServicioListaEspera servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de lista de espera es obligatorio");
    }

    public List<ResumenSolicitud> cargarSolicitudPendientes() {
        return servicio.cargarSolicitudPendientes();
    }

    public ResultadoSetPrioridad setPrioridad(DatosSetPrioridad datos) {
        if (datos == null) {
            return ResultadoSetPrioridad.error("Los datos de prioridad son obligatorios.");
        }
        try {
            servicio.setPrioridad(datos.tipo(), datos.idSolicitud(), datos.prioridad());
            return new ResultadoSetPrioridad(true, "Prioridad de la solicitud "
                    + datos.idSolicitud().trim() + " actualizada a " + datos.prioridad() + ".");
        } catch (DatosPrioridadInvalidosException | SolicitudNoEncontradaException e) {
            return ResultadoSetPrioridad.error(e.getMessage());
        } catch (IllegalStateException e) {
            return ResultadoSetPrioridad.error(ERROR_GUARDAR_PRIORIDAD);
        }
    }
}
