package es.uclm.esi.iso2.radiodiagnostico.cita;

public class EstadoCitaNoRealizableException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public EstadoCitaNoRealizableException(String mensaje) {
        super(mensaje);
    }
}
