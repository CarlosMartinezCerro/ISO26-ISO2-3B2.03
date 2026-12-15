package es.uclm.esi.iso2.radiodiagnostico.estadisticas;

public record PuntuacionMedia(
        Double atencion,
        Double puntualidad,
        Double instalaciones,
        Double informacion,
        Double global,
        int numEncuestas) {
}
