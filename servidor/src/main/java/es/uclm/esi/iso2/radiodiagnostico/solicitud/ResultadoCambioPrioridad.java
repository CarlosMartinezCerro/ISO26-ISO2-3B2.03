package es.uclm.esi.iso2.radiodiagnostico.solicitud;

/** Respuesta que el servidor devuelve al cliente tras intentar cambiar una prioridad (CdU30). */
public record ResultadoCambioPrioridad(boolean correcto, String mensaje) {

    public static ResultadoCambioPrioridad error(String mensaje) {
        return new ResultadoCambioPrioridad(false, mensaje);
    }
}
