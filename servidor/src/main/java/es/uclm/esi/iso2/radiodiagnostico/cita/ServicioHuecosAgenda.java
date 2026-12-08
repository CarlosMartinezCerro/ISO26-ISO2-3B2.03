package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * CdU31 · Gestionar huecos de agenda (RF-22, D-027). Trabaja sobre las agendas del CdU28: cada agenda
 * se divide en huecos de la duración de una cita, que pueden estar libres, ocupados o bloqueados.
 */
public interface ServicioHuecosAgenda {

    int LONGITUD_MAXIMA_MOTIVO = 200;

    /** Huecos de la agenda del médico ese día, con su estado y ordenados por hora. */
    HuecosAgenda consultarHuecos(String dniMedico, LocalDate fecha);

    /** Bloquea un hueco libre de la agenda indicando el motivo. */
    Hueco bloquearHueco(String dniMedico, LocalDate fecha, LocalTime horaInicio, String motivo);

    /** Vuelve a dejar libre un hueco bloqueado. */
    Hueco desbloquearHueco(String dniMedico, LocalDate fecha, LocalTime horaInicio);
}
