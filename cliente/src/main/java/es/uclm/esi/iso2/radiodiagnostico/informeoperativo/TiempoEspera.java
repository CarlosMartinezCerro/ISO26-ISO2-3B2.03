package es.uclm.esi.iso2.radiodiagnostico.informeoperativo;

/** Días entre la solicitud de la prueba y su cita (CdU32). {@code sinFecha}: citas cuya solicitud no tiene fecha. */
public record TiempoEspera(int citas, int sinFecha, double mediaDias, long minimoDias, long maximoDias) {
}
