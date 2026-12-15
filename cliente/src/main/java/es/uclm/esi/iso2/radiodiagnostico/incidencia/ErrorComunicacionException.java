package es.uclm.esi.iso2.radiodiagnostico.incidencia;

/** No se ha podido hablar con el servidor o su respuesta no es válida (CdU8). */
public class ErrorComunicacionException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ErrorComunicacionException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
