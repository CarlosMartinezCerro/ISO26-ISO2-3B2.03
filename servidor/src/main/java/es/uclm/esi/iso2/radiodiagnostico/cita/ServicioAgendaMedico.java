package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.time.LocalDate;
import java.time.LocalTime;

/** CdU28 · Gestionar agenda médico (RF-19). Reglas en D-021. */
public interface ServicioAgendaMedico {

    /** Longitud máxima del nombre de la sala. */
    int LONGITUD_MAXIMA_SALA = 50;

    /** Crea la agenda del médico para ese día o, si ya existe, la modifica. */
    AgendaMedico definirAgenda(String dniMedico, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin,
                               String sala);

    /** Devuelve la agenda del día y sus citas no canceladas, ordenadas por hora. */
    AgendaDia consultarAgenda(String dniMedico, LocalDate fecha);

    /** Cierra (elimina) la agenda del día. Devuelve la agenda que se ha cerrado. */
    AgendaMedico cerrarAgenda(String dniMedico, LocalDate fecha);
}
