package es.uclm.esi.iso2.radiodiagnostico.informeoperativo;

/** Respuesta del CdU32: si se ha podido generar, el mensaje para el usuario y el informe (null si hay error). */
public record ResultadoInformeOperativo(boolean correcto, String mensaje, InformeOperativo informe) {

    public static ResultadoInformeOperativo error(String mensaje) {
        return new ResultadoInformeOperativo(false, mensaje, null);
    }
}
