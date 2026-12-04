package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.time.LocalDate;

/**
 * Acceso del cliente a las agendas de los médicos (CdU28).
 * Lanza {@link ErrorComunicacionException} si no se puede hablar con el servidor.
 */
public interface ClienteAgendaMedico {

    ResultadoAgendaMedico consultarAgenda(String dniMedico, LocalDate fecha);

    ResultadoAgendaMedico definirAgenda(DatosAgendaMedico datos);

    ResultadoAgendaMedico cerrarAgenda(String dniMedico, LocalDate fecha);
}
