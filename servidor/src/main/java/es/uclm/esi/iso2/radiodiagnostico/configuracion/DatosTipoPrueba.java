package es.uclm.esi.iso2.radiodiagnostico.configuracion;

/**
 * Cuerpo de {@code POST /parametros/tipos-prueba} (nombre y admiteSeguimiento) y de
 * {@code PUT /parametros/tipos-prueba/{nombre}} (disponible y admiteSeguimiento; el nombre va en la URL).
 */
public record DatosTipoPrueba(String nombre, Boolean admiteSeguimiento, Boolean disponible) {
}
