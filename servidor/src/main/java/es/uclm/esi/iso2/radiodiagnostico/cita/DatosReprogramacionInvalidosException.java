package es.uclm.esi.iso2.radiodiagnostico.cita;

public class DatosReprogramacionInvalidosException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DatosReprogramacionInvalidosException(String mensaje) {
        super(mensaje);
    }
}
