package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.time.LocalTime;

/**
 * CdU31: un tramo de la agenda de un médico, de la duración de una cita (D-026).
 *
 * @param idCita la cita que lo ocupa (solo si está OCUPADO)
 * @param motivo el motivo del bloqueo (solo si está BLOQUEADO)
 */
public record Hueco(LocalTime horaInicio, LocalTime horaFin, EstadoHueco estado, String idCita, String motivo) {

    static Hueco libre(LocalTime inicio) {
        return new Hueco(inicio, inicio.plus(Cita.DURACION), EstadoHueco.LIBRE, null, null);
    }

    static Hueco ocupado(LocalTime inicio, String idCita) {
        return new Hueco(inicio, inicio.plus(Cita.DURACION), EstadoHueco.OCUPADO, idCita, null);
    }

    static Hueco bloqueado(LocalTime inicio, String motivo) {
        return new Hueco(inicio, inicio.plus(Cita.DURACION), EstadoHueco.BLOQUEADO, null, motivo);
    }
}
