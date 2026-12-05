package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.informe.HistorialClinicoNoDisponibleException;
import es.uclm.esi.iso2.radiodiagnostico.informe.InformeNoEncontradoException;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.CanalNotificacion;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.Notificacion;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.NotificacionInvalidaException;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.PacienteNoEncontradoException;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.PasarelaNoDisponibleException;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.ResultadoNotificacion;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.ServicioNotificacionInforme;
import java.util.Objects;

/** Controlador del CdU7: traduce el resultado del servicio y sus errores a un {@link ResultadoNotificacion}. */
public class ControladorNotificacionInforme {

    static final String PASARELA_NO_DISPONIBLE = ControladorNotificaciones.PASARELA_NO_DISPONIBLE;
    static final String ERROR_INTERNO = ControladorNotificaciones.ERROR_INTERNO;
    static final String HISTORIAL_NO_DISPONIBLE =
            "El historial clínico no está disponible. Inténtelo de nuevo más tarde.";

    private final ServicioNotificacionInforme servicio;

    public ControladorNotificacionInforme(ServicioNotificacionInforme servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio es obligatorio");
    }

    public ResultadoNotificacion notificarInforme(long idInforme, CanalNotificacion canal) {
        try {
            Notificacion n = servicio.notificarInforme(idInforme, canal);
            String como = n.canal() == CanalNotificacion.SMS
                    ? "por SMS al " + n.destino()
                    : "en su aplicación";
            return new ResultadoNotificacion(true,
                    "Se ha avisado al paciente " + n.dniPaciente() + " del informe " + idInforme + " " + como
                            + " (" + n.id() + ").", n.id());
        } catch (NotificacionInvalidaException | PacienteNoEncontradoException | InformeNoEncontradoException e) {
            return new ResultadoNotificacion(false, e.getMessage(), null);
        } catch (PasarelaNoDisponibleException e) {
            return new ResultadoNotificacion(false, PASARELA_NO_DISPONIBLE, null);
        } catch (HistorialClinicoNoDisponibleException e) {
            return new ResultadoNotificacion(false, HISTORIAL_NO_DISPONIBLE, null);
        } catch (IllegalStateException e) {
            return new ResultadoNotificacion(false, ERROR_INTERNO, null);
        }
    }
}
