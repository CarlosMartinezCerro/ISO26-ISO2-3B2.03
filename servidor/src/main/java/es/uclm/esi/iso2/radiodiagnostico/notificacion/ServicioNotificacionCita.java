package es.uclm.esi.iso2.radiodiagnostico.notificacion;

import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;

/** Prepara el aviso de una cita reprogramada y delega entrega e historial en CdU5. */
public interface ServicioNotificacionCita {

    Notificacion notificarCita(Cita cita, CanalNotificacion canal);
}
