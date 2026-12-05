package es.uclm.esi.iso2.radiodiagnostico.cita;

public class CitaNoCancelableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public CitaNoCancelableException(String mensaje) {
        super(mensaje);
    }
}
