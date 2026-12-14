package es.uclm.esi.iso2.radiodiagnostico.informeoperativo;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Ocupación de una agenda (CdU28) en el informe operativo del CdU32: cuántos huecos tiene la franja (de lo que
 * dura una cita: 30 minutos por defecto, configurable en el CdU33) y cuántos tienen una cita no cancelada.
 */
public record OcupacionAgenda(String dniMedico, LocalDate fecha, String sala, LocalTime horaInicio,
        LocalTime horaFin, int huecos, int ocupados, double porcentaje) {
}
