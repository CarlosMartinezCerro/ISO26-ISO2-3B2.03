package es.uclm.esi.iso2.radiodiagnostico.configuracion;

public class DatosParametrosInvalidosException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DatosParametrosInvalidosException(String mensaje) {
        super(mensaje);
    }
}
