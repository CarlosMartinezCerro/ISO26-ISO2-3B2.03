package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoConfirmableException;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosConfirmacionInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoConfirmacion;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioConfirmacionCitas;
import java.util.Objects;

/**
 * Controlador del servidor para el CdU2 · Confirmar cita.
 * Recibe las peticiones del cliente, llama al modelo y convierte sus
 * excepciones en respuestas con un mensaje que el cliente puede mostrar.
 */
public class ControladorConfirmacionCitas {

    /** Mensaje para fallos internos (PF-1): no se muestra el detalle al cliente. */
    static final String ERROR_INTERNO =
            "No se ha podido confirmar la cita. Inténtelo de nuevo más tarde.";

    private final ServicioConfirmacionCitas servicio;

    public ControladorConfirmacionCitas(ServicioConfirmacionCitas servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de confirmación es obligatorio");
    }

    public ResultadoConfirmacion confirmarCita(String idCita, String dniPaciente) {
        try {
            Cita cita = servicio.confirmarCita(idCita, dniPaciente);
            return new ResultadoConfirmacion(true, "Cita " + cita.id() + " confirmada para el "
                    + cita.fechaHora() + " en " + cita.sala() + ".");
        } catch (DatosConfirmacionInvalidosException | CitaNoEncontradaException
                 | CitaNoConfirmableException e) {
            return new ResultadoConfirmacion(false, e.getMessage());
        } catch (IllegalStateException e) {
            return new ResultadoConfirmacion(false, ERROR_INTERNO);
        }
    }
}
