package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.time.LocalDate;

/** Solicitud de un médico recibida desde el servidor (CdU14). Por ahora todas son de seguimiento (D-019). */
public record SolicitudMedico(
        String id,
        String origen,
        String dniPaciente,
        String tipoPrueba,
        String prioridad,
        LocalDate fechaPrevista,
        String estado) {
}
