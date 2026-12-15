package es.uclm.esi.iso2.radiodiagnostico.configuracion;

import java.time.LocalTime;

/** Cuerpo de {@code PUT /parametros/horario} (CdU33). */
public record DatosHorario(LocalTime horaApertura, LocalTime horaCierre, Integer duracionMinutos) {
}
