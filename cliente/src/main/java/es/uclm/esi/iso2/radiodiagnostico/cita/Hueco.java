package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.time.LocalTime;

/**
 * Un hueco de la agenda de un médico, tal como lo devuelve el servidor (CdU31).
 *
 * @param estado LIBRE, OCUPADO o BLOQUEADO
 * @param idCita la cita que lo ocupa (solo si está OCUPADO)
 * @param motivo el motivo del bloqueo (solo si está BLOQUEADO)
 */
public record Hueco(LocalTime horaInicio, LocalTime horaFin, String estado, String idCita, String motivo) {

    public static final String LIBRE = "LIBRE";
    public static final String OCUPADO = "OCUPADO";
    public static final String BLOQUEADO = "BLOQUEADO";

    public boolean estaLibre() {
        return LIBRE.equals(estado);
    }

    public boolean estaBloqueado() {
        return BLOQUEADO.equals(estado);
    }
}
