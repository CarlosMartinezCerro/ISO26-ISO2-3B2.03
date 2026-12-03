package es.uclm.esi.iso2.radiodiagnostico.cita;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import java.time.LocalDate;

/**
 * Solicitud de un médico tal como la ve en el CdU14. Es un resumen para la consulta, como
 * {@code SeguimientoPeriodico} en el CdU11: no se guarda.
 * Por ahora cada una es una repetición de una prueba de seguimiento (CdU13), porque las
 * solicitudes diagnósticas del CdU12 no guardan el médico (D-019).
 *
 * @param id            identificador de la repetición
 * @param origen        {@link #SEGUIMIENTO}
 * @param fechaPrevista fecha en la que está prevista la prueba
 */
public record SolicitudMedico(String id, String origen, String dniPaciente, String tipoPrueba,
                              PrioridadSolicitud prioridad, LocalDate fechaPrevista,
                              EstadoSolicitud estado) {

    /** Repetición de una prueba de seguimiento periódica (CdU13). */
    public static final String SEGUIMIENTO = "SEGUIMIENTO";
}
