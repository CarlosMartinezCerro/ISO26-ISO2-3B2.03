package es.uclm.esi.iso2.radiodiagnostico.cita;

import es.uclm.esi.iso2.radiodiagnostico.notificacion.CanalNotificacion;
import java.time.LocalDateTime;

/** Cuerpo de la petición de CdU26/CdU6: fecha, motivo y canal (el id va en la URL). */
public record DatosReprogramacionCita(LocalDateTime nuevaFechaHora, String motivo, CanalNotificacion canal) {

    /** Mantiene el constructor anterior para consumidores que aún usan solo CdU26. */
    public DatosReprogramacionCita(LocalDateTime nuevaFechaHora, String motivo) {
        this(nuevaFechaHora, motivo, null);
    }
}
