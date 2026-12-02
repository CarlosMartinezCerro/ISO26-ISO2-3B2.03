package es.uclm.esi.iso2.radiodiagnostico.cita;

public class CitaNoReprogramableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public CitaNoReprogramableException(String mensaje) {
        super(mensaje);
    }
}
