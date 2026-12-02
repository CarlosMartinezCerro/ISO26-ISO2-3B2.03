package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.cita.Cancelacion;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoCancelableException;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosCancelacionInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoCancelacion;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioCancelacionCitas;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Controlador del servidor para el CdU27 · Cancelar cita solicitada.
 * Llama al modelo y convierte sus excepciones en un resultado con un mensaje que el cliente muestra.
 */
public class ControladorCancelacionCitas {

    /** Mensaje para fallos internos: no se muestra el detalle al cliente. */
    static final String ERROR_INTERNO =
            "No se ha podido cancelar la cita. Inténtelo de nuevo más tarde.";

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final ServicioCancelacionCitas servicio;

    public ControladorCancelacionCitas(ServicioCancelacionCitas servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de cancelación es obligatorio");
    }

    public ResultadoCancelacion cancelarCita(String idCita, String motivo) {
        try {
            Cancelacion cancelacion = servicio.cancelarCita(idCita, motivo);
            return new ResultadoCancelacion(true, "Cita " + cancelacion.cita().id()
                    + " del " + cancelacion.cita().fechaHora().format(FECHA)
                    + " en " + cancelacion.cita().sala() + " cancelada.");
        } catch (DatosCancelacionInvalidosException | CitaNoEncontradaException
                 | CitaNoCancelableException e) {
            return new ResultadoCancelacion(false, e.getMessage());
        } catch (RuntimeException e) {
            // PF-3: cualquier otro fallo (base de datos, repositorio...) se responde con un mensaje
            // genérico, en vez de un error 500 sin cuerpo que el cliente no sabe leer.
            return new ResultadoCancelacion(false, ERROR_INTERNO);
        }
    }
}
