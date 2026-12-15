package es.uclm.esi.iso2.radiodiagnostico.estadisticas;

public record ResultadoEstadisticas(boolean correcto, String mensaje, Estadisticas estadisticas) {

    public static ResultadoEstadisticas error(String mensaje) {
        return new ResultadoEstadisticas(false, mensaje, null);
    }
}
