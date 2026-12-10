package es.uclm.esi.iso2.radiodiagnostico.configuracion;

/**
 * Datos de un tipo de prueba que recoge la vista del CdU33: para el alta, el nombre y si admite seguimiento
 * (disponible es null); para el cambio, el nombre del tipo seleccionado, si está disponible y si admite seguimiento.
 */
public record DatosTipoPrueba(String nombre, Boolean admiteSeguimiento, Boolean disponible) {
}
