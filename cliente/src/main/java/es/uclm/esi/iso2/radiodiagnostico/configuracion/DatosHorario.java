package es.uclm.esi.iso2.radiodiagnostico.configuracion;

import java.time.LocalTime;

/** Horario que recoge la vista del CdU33. */
public record DatosHorario(LocalTime horaApertura, LocalTime horaCierre, Integer duracionMinutos) {
}
