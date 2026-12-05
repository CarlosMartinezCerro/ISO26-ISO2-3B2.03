package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.time.LocalDate;

/** Resumen de solicitud diagnóstica o repetición de seguimiento recibido desde CdU14. */
public record SolicitudMedico(
        String id,
        String origen,
        String dniPaciente,
        String tipoPrueba,
        String prioridad,
        LocalDate fechaPrevista,
        String idSeguimiento,
        String estado) {

    public SolicitudMedico(String id, String origen, String dniPaciente, String tipoPrueba,
                           String prioridad, LocalDate fechaPrevista, String estado) {
        this(id, origen, dniPaciente, tipoPrueba, prioridad, fechaPrevista, null, estado);
    }
}
