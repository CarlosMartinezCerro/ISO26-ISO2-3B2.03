package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import java.time.LocalDateTime;

/** Solicitud diagnóstica recibida desde el servidor (CdU30). La fecha es null en las solicitudes históricas. */
public record SolicitudPrueba(
        String id,
        String dniPaciente,
        String dniMedico,
        String tipoPrueba,
        String prioridad,
        String estado,
        LocalDateTime fechaSolicitud) {
}
