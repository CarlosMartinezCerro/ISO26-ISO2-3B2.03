package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Acceso del cliente a los huecos de las agendas de los médicos (CdU31).
 * Lanza {@link ErrorComunicacionException} si no se puede hablar con el servidor.
 */
public interface ClienteHuecosAgenda {

    ResultadoHuecosAgenda consultarHuecos(String dniMedico, LocalDate fecha);

    ResultadoHuecosAgenda bloquearHueco(String dniMedico, LocalDate fecha, LocalTime hora, String motivo);

    ResultadoHuecosAgenda desbloquearHueco(String dniMedico, LocalDate fecha, LocalTime hora);
}
