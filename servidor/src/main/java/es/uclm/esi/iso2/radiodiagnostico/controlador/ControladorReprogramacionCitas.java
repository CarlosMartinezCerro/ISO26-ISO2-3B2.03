package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoReprogramableException;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosReprogramacionCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosReprogramacionInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.cita.FueraDeHorarioException;
import es.uclm.esi.iso2.radiodiagnostico.cita.HuecoOcupadoException;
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
        try {
            Cita cita = servicio.reprogramar(idCita, datos.nuevaFechaHora(), datos.motivo());
            return new ResultadoReprogramacion(true, "Cita " + cita.id() + " reprogramada para el "
                    + cita.fechaHora().format(FORMATO_FECHA) + " en " + cita.sala()
                    + ". El paciente debe confirmar la nueva fecha.");
        } catch (DatosReprogramacionInvalidosException | CitaNoEncontradaException
                 | CitaNoReprogramableException | FueraDeHorarioException | HuecoOcupadoException e) {
            return new ResultadoReprogramacion(false, e.getMessage());
        } catch (IllegalStateException e) {
            // Fallo de la base de datos: no se muestran detalles internos al cliente.
            return new ResultadoReprogramacion(false, ERROR_GUARDAR_CITA);
        }
    }
}
