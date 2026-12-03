package es.uclm.esi.iso2.radiodiagnostico.cita;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import java.time.LocalDate;

/**
 * Solicitud de un médico tal como la ve en el CdU14. Es un resumen para la consulta, como
 * {@code SeguimientoPeriodico} en el CdU11: no se guarda.
 * Puede representar una repetición de seguimiento (CdU13) o una solicitud diagnóstica (CdU12).
 *
 * @param id            identificador de la solicitud o repetición
 * @param origen        {@link #SEGUIMIENTO} o {@link #DIAGNOSTICA}
 * @param idSeguimiento identificador padre para poder cancelar una repetición desde CdU15; null
 *                      para solicitudes diagnósticas
 * @param fechaPrevista fecha en la que está prevista la prueba
 */
public record SolicitudMedico(String id, String origen, String dniPaciente, String tipoPrueba,
                              PrioridadSolicitud prioridad, LocalDate fechaPrevista,
                              String idSeguimiento,
                              EstadoSolicitud estado) {

    /** Compatibilidad con los resúmenes CdU14 anteriores, que no exponían el identificador padre. */
    public SolicitudMedico(String id, String origen, String dniPaciente, String tipoPrueba,
                           PrioridadSolicitud prioridad, LocalDate fechaPrevista, EstadoSolicitud estado) {
        this(id, origen, dniPaciente, tipoPrueba, prioridad, fechaPrevista, null, estado);
    }

    /** Repetición de una prueba de seguimiento periódica (CdU13). */
    public static final String SEGUIMIENTO = "SEGUIMIENTO";
    public static final String DIAGNOSTICA = "DIAGNOSTICA";
}
