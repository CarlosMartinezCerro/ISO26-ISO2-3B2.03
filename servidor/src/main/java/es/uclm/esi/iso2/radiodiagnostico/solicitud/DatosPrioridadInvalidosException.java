package es.uclm.esi.iso2.radiodiagnostico.solicitud;

public class DatosPrioridadInvalidosException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DatosPrioridadInvalidosException(String mensaje) {
        super(mensaje);
    }
}
