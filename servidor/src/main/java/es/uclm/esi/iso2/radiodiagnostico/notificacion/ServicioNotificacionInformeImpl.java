package es.uclm.esi.iso2.radiodiagnostico.notificacion;

import es.uclm.esi.iso2.radiodiagnostico.informe.Informe;
import es.uclm.esi.iso2.radiodiagnostico.informe.ServicioInforme;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/** Implementación del CdU7: busca el informe y avisa a su paciente con el servicio del CdU5. */
public class ServicioNotificacionInformeImpl implements ServicioNotificacionInforme {

    static final String ASUNTO = "Informe disponible";
    /** PF-1: la especialidad se corta para que el aviso no pase de los 500 caracteres del CdU5. */
    static final int MAXIMO_ESPECIALIDAD = 60;
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ServicioInforme informes;
    private final ServicioNotificaciones notificaciones;

    public ServicioNotificacionInformeImpl(ServicioInforme informes, ServicioNotificaciones notificaciones) {
        this.informes = Objects.requireNonNull(informes, "El servicio de informes es obligatorio");
        this.notificaciones = Objects.requireNonNull(notificaciones, "El servicio de notificaciones es obligatorio");
    }

    @Override
    public Notificacion notificarInforme(long idInforme, CanalNotificacion canal) {
        if (canal == null) {
            throw new NotificacionInvalidaException("El campo canal es obligatorio.");
        }
        Informe informe = informes.obtenerInforme(idInforme);
        if (informe == null || informe.dniPaciente() == null || informe.dniPaciente().isBlank()) {
            throw new NotificacionInvalidaException("El informe " + idInforme + " no tiene paciente.");
        }
        DatosNotificacion datos = new DatosNotificacion(informe.dniPaciente(), canal, ASUNTO, mensaje(idInforme, informe));
        return notificaciones.notificar(datos, TipoNotificacion.INFORME);
    }

    /** "Su informe de <especialidad> del <fecha> ya está disponible. ... número <id>." */
    static String mensaje(long idInforme, Informe informe) {
        StringBuilder texto = new StringBuilder("Su informe");
        if (informe.especialidad() != null && !informe.especialidad().isBlank()) {
            texto.append(" de ").append(cortar(informe.especialidad().trim()));
        }
        if (informe.fecha() != null) {
            texto.append(" del ").append(FECHA.format(informe.fecha()));
        }
        return texto.append(" ya está disponible. Puede consultarlo en la aplicación con el número ")
                .append(idInforme).append('.').toString();
    }

    /** PF-1: una especialidad de más de 60 caracteres se deja en 57 y "...". */
    private static String cortar(String especialidad) {
        return especialidad.length() <= MAXIMO_ESPECIALIDAD
                ? especialidad
                : especialidad.substring(0, MAXIMO_ESPECIALIDAD - 3) + "...";
    }
}
