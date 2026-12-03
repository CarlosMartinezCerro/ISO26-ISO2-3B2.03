package es.uclm.esi.iso2.radiodiagnostico.cita;

public class DatosCambioInvalidosException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DatosCambioInvalidosException(String mensaje) {
        super(mensaje);
    }
}
