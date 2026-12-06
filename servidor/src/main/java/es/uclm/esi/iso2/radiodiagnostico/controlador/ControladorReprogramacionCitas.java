package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoReprogramableException;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosReprogramacionCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosReprogramacionInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoNotificacionReprogramacion;
import es.uclm.esi.iso2.radiodiagnostico.cita.FueraDeHorarioException;
import es.uclm.esi.iso2.radiodiagnostico.cita.HuecoOcupadoException;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoReprogramacionConNotificacion;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoReprogramacion;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioReprogramacionCitas;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

/**
 * Controlador del servidor para el CdU26 · Reprogramar cita.
 * Recibe las peticiones del cliente, llama al modelo y convierte sus
 * excepciones en respuestas con un mensaje que el cliente puede mostrar.
 */
public class ControladorReprogramacionCitas {

    static final String ERROR_GUARDAR_CITA =
            "No se ha podido reprogramar la cita. Inténtelo de nuevo más tarde.";
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final ServicioReprogramacionCitas servicio;

    public ControladorReprogramacionCitas(ServicioReprogramacionCitas servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de reprogramación es obligatorio");
    }

    public List<Cita> buscarCitas(String idCitaODni) {
        return servicio.buscarCitas(idCitaODni);
    }

    public ResultadoReprogramacion reprogramarCita(String idCita, DatosReprogramacionCita datos) {
        if (datos == null) {
            return new ResultadoReprogramacion(false, "La petición de reprogramación no tiene un formato válido.",
                    EstadoNotificacionReprogramacion.NO_APLICA);
        }
        try {
            ResultadoReprogramacionConNotificacion resultado = servicio.reprogramarYNotificar(
                    idCita, datos.nuevaFechaHora(), datos.motivo(), datos.canal());
            Cita cita = resultado.cita();
            String mensaje = "Cita " + cita.id() + " reprogramada para el "
                    + cita.fechaHora().format(FORMATO_FECHA) + " en " + cita.sala()
                    + ". El paciente debe confirmar la nueva fecha.";
            return switch (resultado.estadoNotificacion()) {
                case ENVIADA -> new ResultadoReprogramacion(true,
                        mensaje + " El aviso se ha enviado por " + datos.canal() + ".", resultado.estadoNotificacion());
                case NO_ENVIADA -> new ResultadoReprogramacion(true,
                        mensaje + " La cita se ha reprogramado, pero no se pudo enviar el aviso al paciente: "
                                + resultado.detalleNotificacion(), resultado.estadoNotificacion());
                case NO_CONFIRMADA -> new ResultadoReprogramacion(true,
                        mensaje + " La cita se ha reprogramado, pero " + resultado.detalleNotificacion(),
                        resultado.estadoNotificacion());
                case NO_APLICA -> new ResultadoReprogramacion(true, mensaje, resultado.estadoNotificacion());
            };
        } catch (DatosReprogramacionInvalidosException | CitaNoEncontradaException
                 | CitaNoReprogramableException | FueraDeHorarioException | HuecoOcupadoException e) {
            return new ResultadoReprogramacion(false, e.getMessage(), EstadoNotificacionReprogramacion.NO_APLICA);
        } catch (IllegalStateException e) {
            // Fallo de la base de datos: no se muestran detalles internos al cliente.
            return new ResultadoReprogramacion(false, ERROR_GUARDAR_CITA, EstadoNotificacionReprogramacion.NO_APLICA);
        }
    }
}
