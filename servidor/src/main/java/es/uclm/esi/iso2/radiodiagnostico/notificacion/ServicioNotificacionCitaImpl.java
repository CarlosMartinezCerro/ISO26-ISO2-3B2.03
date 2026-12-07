package es.uclm.esi.iso2.radiodiagnostico.notificacion;

import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/** Implementación del CdU6; la entrega y persistencia pertenecen al servicio genérico CdU5. */
public class ServicioNotificacionCitaImpl implements ServicioNotificacionCita {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String PREFIJO_ASUNTO = "Cita ";

    private final ServicioNotificaciones notificaciones;

    public ServicioNotificacionCitaImpl(ServicioNotificaciones notificaciones) {
        this.notificaciones = Objects.requireNonNull(notificaciones, "El servicio de notificaciones es obligatorio");
    }

    @Override
    public Notificacion notificarCita(Cita cita, CanalNotificacion canal) {
        Objects.requireNonNull(cita, "La cita es obligatoria");
        if (canal == null) {
            throw new NotificacionInvalidaException("El campo canal es obligatorio.");
        }
        String mensaje = mensaje(cita);
        return notificaciones.notificar(
                new DatosNotificacion(cita.dniPaciente(), canal, asunto(cita), mensaje), TipoNotificacion.CITA);
    }

    /** El asunto incluye referencia y fecha; el mensaje conserva el identificador completo. */
    static String asunto(Cita cita) {
        String fecha = FECHA.format(cita.fechaHora());
        String sufijo = " · " + fecha;
        int longitudDisponible = ServicioNotificacionesImpl.MAXIMO_ASUNTO - PREFIJO_ASUNTO.length() - sufijo.length();
        String id = cita.id();
        String identificador = id.length() <= longitudDisponible
                ? id
                : id.substring(0, longitudDisponible - 3) + "...";
        return PREFIJO_ASUNTO + identificador + sufijo;
    }

    static String mensaje(Cita cita) {
        return "La cita " + cita.id() + " se ha reprogramado para el "
                + FECHA.format(cita.fechaHora()) + ".";
    }
}
