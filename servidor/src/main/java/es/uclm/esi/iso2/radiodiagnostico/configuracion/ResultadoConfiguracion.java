package es.uclm.esi.iso2.radiodiagnostico.configuracion;

/** Respuesta que el servidor devuelve al cliente tras intentar cambiar un parámetro (CdU33). */
public record ResultadoConfiguracion(boolean correcto, String mensaje) {

    public static ResultadoConfiguracion error(String mensaje) {
        return new ResultadoConfiguracion(false, mensaje);
    }
}
