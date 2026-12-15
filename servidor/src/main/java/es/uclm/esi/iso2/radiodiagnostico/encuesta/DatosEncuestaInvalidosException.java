package es.uclm.esi.iso2.radiodiagnostico.encuesta;

/** CdU9: faltan datos de la encuesta o alguno no es válido. */
public class DatosEncuestaInvalidosException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DatosEncuestaInvalidosException(String mensaje) {
        super(mensaje);
    }
}
