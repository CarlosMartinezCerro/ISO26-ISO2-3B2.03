package es.uclm.esi.iso2.radiodiagnostico.informeoperativo;

import java.time.LocalDate;
import java.time.LocalTime;

/** Ocupación de una agenda en el informe operativo del CdU32 (huecos de 30 minutos). */
public record OcupacionAgenda(String dniMedico, LocalDate fecha, String sala, LocalTime horaInicio,
        LocalTime horaFin, int huecos, int ocupados, double porcentaje) {
}
