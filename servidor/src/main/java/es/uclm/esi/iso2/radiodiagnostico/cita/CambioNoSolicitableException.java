package es.uclm.esi.iso2.radiodiagnostico.cita;

public class CambioNoSolicitableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public CambioNoSolicitableException(String mensaje) {
        super(mensaje);
    }
}
