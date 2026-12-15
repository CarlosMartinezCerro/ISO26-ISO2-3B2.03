package es.uclm.esi.iso2.radiodiagnostico.configuracion;

/** Tipo de prueba del catálogo recibido del servidor (CdU33). */
public record TipoPrueba(String nombre, boolean admiteSeguimiento, boolean disponible) {
}
