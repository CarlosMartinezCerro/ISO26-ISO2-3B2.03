package es.uclm.esi.iso2.radiodiagnostico.cita;

public class DatosCancelacionInvalidosException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DatosCancelacionInvalidosException(String mensaje) {
        super(mensaje);
    }
}
