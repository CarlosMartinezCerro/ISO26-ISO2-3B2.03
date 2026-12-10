package es.uclm.esi.iso2.radiodiagnostico.informeoperativo;

/**
 * Tiempo de espera del CdU32: días entre que el médico pide la prueba (CdU12) y el día de su cita (CdU25).
 *
 * @param citas       citas del periodo con la fecha de la solicitud conocida
 * @param sinFecha    citas del periodo cuya solicitud no tiene fecha (anteriores al CdU30) o no existe
 * @param mediaDias   media en días, con un decimal; 0 si no hay citas
 * @param minimoDias  espera más corta; 0 si no hay citas
 * @param maximoDias  espera más larga; 0 si no hay citas
 */
public record TiempoEspera(int citas, int sinFecha, double mediaDias, long minimoDias, long maximoDias) {
}
