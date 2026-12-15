package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.DatosEncuesta;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.DatosEncuestaInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.Encuesta;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.EncuestaNoDisponibleException;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.EncuestaYaRespondidaException;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.ResultadoEncuesta;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.ServicioEncuestas;
import java.util.Objects;

/** CdU9 · Responder encuesta: traduce el resultado del servicio en un {@link ResultadoEncuesta}. */
public class ControladorEncuestas {

    static final String ERROR_INTERNO = "No se ha podido guardar la encuesta. Inténtelo de nuevo más tarde.";

    private final ServicioEncuestas servicio;

    public ControladorEncuestas(ServicioEncuestas servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de encuestas es obligatorio");
    }

    public ResultadoEncuesta responder(String idCita, DatosEncuesta datos) {
        try {
            Encuesta encuesta = servicio.responder(idCita, datos);
            return new ResultadoEncuesta(true, "Gracias por responder la encuesta de la cita " + encuesta.idCita()
                    + " (" + encuesta.id() + ").", encuesta.id());
        } catch (DatosEncuestaInvalidosException | CitaNoEncontradaException | EncuestaNoDisponibleException
                 | EncuestaYaRespondidaException e) {
            return new ResultadoEncuesta(false, e.getMessage(), null);
        } catch (RuntimeException e) {
            // Fallos de la base de datos o del repositorio: mensaje genérico, sin detalles internos.
            return new ResultadoEncuesta(false, ERROR_INTERNO, null);
        }
    }
}
