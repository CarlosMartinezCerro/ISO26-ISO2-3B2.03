package es.uclm.esi.iso2.radiodiagnostico.cita;

import es.uclm.esi.iso2.radiodiagnostico.notificacion.CanalNotificacion;
import java.time.LocalDateTime;

public record DatosReprogramacionCita(
        String idCita, LocalDateTime nuevaFechaHora, String motivo, CanalNotificacion canal) {

    /** Mantiene compatibilidad de construcción con el CdU26 previo; sin canal no se envía la petición. */
    public DatosReprogramacionCita(String idCita, LocalDateTime nuevaFechaHora, String motivo) {
        this(idCita, nuevaFechaHora, motivo, null);
    }
}
