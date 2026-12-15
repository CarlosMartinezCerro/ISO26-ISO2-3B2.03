package es.uclm.esi.iso2.radiodiagnostico.estadisticas;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import java.util.List;
import java.util.Map;

public record Estadisticas(
        Integer numPacientes,
        Integer numSolicitudesDiagnosticas,
        Integer numSolicitudesSeguimiento,
        Map<PrioridadSolicitud, Integer> solicitudesPorPrioridad,
        Integer numCitas,
        Integer citasAsignadas,
        Integer citasConfirmadas,
        Integer citasRealizadas,
        Integer citasCanceladas,
        List<PuntuacionMedico> puntuacionesMedicos,
        PuntuacionMedia puntuacionMedia,
        List<String> avisos) {

    public Estadisticas {
        solicitudesPorPrioridad = solicitudesPorPrioridad == null ? null : Map.copyOf(solicitudesPorPrioridad);
        puntuacionesMedicos = puntuacionesMedicos == null ? null : List.copyOf(puntuacionesMedicos);
        avisos = avisos == null ? null : List.copyOf(avisos);
    }
}
