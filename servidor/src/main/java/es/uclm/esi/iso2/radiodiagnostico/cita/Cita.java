package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Cita asignada por el personal administrativo para una solicitud concreta.
 *
 * @param motivoCambio motivo de la última reprogramación (CdU26), o null si no se ha reprogramado
 * @param numReprogramaciones veces que se ha reprogramado la cita (CdU26)
 */
public record Cita(String id, String idSolicitud, String dniPaciente, String tipoPrueba,
                   LocalDateTime fechaHora, String sala, EstadoCita estado,
                   String motivoCambio, int numReprogramaciones) {

    // Valores por defecto del horario de citación. Desde el CdU33 (D-026) se pueden configurar:
    // los servicios leen el valor configurado de configuracion.ParametrosSistema.
    /** Lo que dura cualquier cita. */
    public static final Duration DURACION = Duration.ofMinutes(30);
    /** Hora a partir de la cual puede empezar una cita. */
    public static final LocalTime HORA_APERTURA = LocalTime.of(8, 0);
    /** Hora a la que tiene que haber terminado cualquier cita. */
    public static final LocalTime HORA_CIERRE = LocalTime.of(20, 0);

    /** Cita que no se ha reprogramado nunca. */
    public Cita(String id, String idSolicitud, String dniPaciente, String tipoPrueba,
                LocalDateTime fechaHora, String sala, EstadoCita estado) {
        this(id, idSolicitud, dniPaciente, tipoPrueba, fechaHora, sala, estado, null, 0);
    }

    /**
     * CdU26: la misma cita en otra fecha. Vuelve a ASIGNADA, aunque estuviera CONFIRMADA,
     * para que el paciente confirme la nueva fecha (CdU2).
     */
    public Cita reprogramar(LocalDateTime nuevaFechaHora, String motivo) {
        return new Cita(id, idSolicitud, dniPaciente, tipoPrueba, nuevaFechaHora, sala,
                EstadoCita.ASIGNADA, motivo, numReprogramaciones + 1);
    }
}
