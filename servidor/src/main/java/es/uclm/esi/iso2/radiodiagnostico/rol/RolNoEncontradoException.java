package es.uclm.esi.iso2.radiodiagnostico.rol;

/** CdU34 · El rol indicado no existe (404). */
public class RolNoEncontradoException extends RuntimeException {

    public RolNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
