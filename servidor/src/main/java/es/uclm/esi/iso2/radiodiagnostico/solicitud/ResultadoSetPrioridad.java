package es.uclm.esi.iso2.radiodiagnostico.solicitud;

public record ResultadoSetPrioridad(boolean correcto, String mensaje) {

    public static ResultadoSetPrioridad error(String mensaje) {
        return new ResultadoSetPrioridad(false, mensaje);
    }
}
