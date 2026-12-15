package es.uclm.esi.iso2.radiodiagnostico.informeoperativo;

/** No se ha podido hablar con el servidor en el CdU32 (sin conexión, respuesta vacía o URL mal escrita). */
public class ErrorComunicacionException extends RuntimeException {

    public ErrorComunicacionException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
