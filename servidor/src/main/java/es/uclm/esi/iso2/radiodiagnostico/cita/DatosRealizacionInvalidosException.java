package es.uclm.esi.iso2.radiodiagnostico.cita;

public class DatosRealizacionInvalidosException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public DatosRealizacionInvalidosException(String mensaje) {
        super(mensaje);
    }
}
