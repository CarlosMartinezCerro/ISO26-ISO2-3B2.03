package es.uclm.esi.iso2.radiodiagnostico.informeoperativo;

/** Respuesta del servidor en el CdU32: si se ha generado, el mensaje y el informe (null si hay error). */
public record ResultadoInformeOperativo(boolean correcto, String mensaje, InformeOperativo informe) {
}
