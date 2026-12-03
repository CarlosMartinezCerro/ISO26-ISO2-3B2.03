package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.cita.Cancelacion;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoCancelableException;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosCancelacionInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoCancelacion;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioCancelacionCitasPaciente;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/** CdU4 · Cancelar cita: traduce el resultado del servicio en un {@link ResultadoCancelacion}. */
public class ControladorCancelacionCitasPaciente {

    static final String ERROR_INTERNO =
            "No se ha podido cancelar la cita. Inténtelo de nuevo más tarde.";

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final ServicioCancelacionCitasPaciente servicio;

    public ControladorCancelacionCitasPaciente(ServicioCancelacionCitasPaciente servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de cancelación es obligatorio");
    }

    public ResultadoCancelacion cancelarCita(String idCita, String dniPaciente, String motivo) {
        try {
            Cancelacion cancelacion = servicio.cancelarCita(idCita, dniPaciente, motivo);
            return new ResultadoCancelacion(true, "Su cita " + cancelacion.cita().id()
                    + " del " + cancelacion.cita().fechaHora().format(FECHA)
                    + " en " + cancelacion.cita().sala() + " ha quedado cancelada.");
        } catch (DatosCancelacionInvalidosException | CitaNoEncontradaException
                 | CitaNoCancelableException e) {
            return new ResultadoCancelacion(false, e.getMessage());
        } catch (RuntimeException e) {
            // Fallos de la base de datos o del repositorio: mensaje genérico, sin detalles internos.
            return new ResultadoCancelacion(false, ERROR_INTERNO);
        }
    }
}
