package es.uclm.esi.iso2.radiodiagnostico.configuracion;

public class TipoPruebaNoEncontradoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public TipoPruebaNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
