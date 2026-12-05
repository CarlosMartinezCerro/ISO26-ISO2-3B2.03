package es.uclm.esi.iso2.radiodiagnostico.notificacion;

/**
 * CdU7 · Notificar informe: avisa al paciente de que su informe ya está disponible.
 * Reutiliza el servicio de notificaciones del CdU5 con el tipo {@link TipoNotificacion#INFORME}.
 */
public interface ServicioNotificacionInforme {

    /**
     * Notifica al paciente del informe indicado.
     *
     * @param idInforme número del informe
     * @param canal canal por el que se avisa (SMS o aplicación)
     * @return la notificación enviada y guardada
     * @throws NotificacionInvalidaException si falta el canal, el informe no tiene paciente o el aviso
     *         no cumple las reglas del CdU5
     * @throws es.uclm.esi.iso2.radiodiagnostico.informe.InformeNoEncontradoException si el informe no existe
     * @throws es.uclm.esi.iso2.radiodiagnostico.informe.HistorialClinicoNoDisponibleException si no se puede
     *         consultar el historial clínico
     * @throws PacienteNoEncontradoException si el paciente del informe no está dado de alta
     * @throws PasarelaNoDisponibleException si no se ha podido entregar (no se guarda)
     * @throws IllegalStateException si falla la base de datos
     */
    Notificacion notificarInforme(long idInforme, CanalNotificacion canal);
}
