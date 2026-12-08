package es.uclm.esi.iso2.radiodiagnostico.estadisticas;

public record PuntuacionMedico(
        String dniMedico,
        Double atencion,
        Double puntualidad,
        Double instalaciones,
        Double informacion,
        Double global,
        int numEncuestas) {
}
