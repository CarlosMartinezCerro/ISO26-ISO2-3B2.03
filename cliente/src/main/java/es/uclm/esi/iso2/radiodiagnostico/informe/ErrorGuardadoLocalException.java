package es.uclm.esi.iso2.radiodiagnostico.informe;

/**
 * CdU39 (D-028): el informe no se ha podido guardar en el fichero local. El mensaje ya está
 * redactado para el usuario (ruta y motivo); la causa original queda en {@link #getCause()}.
 */
public class ErrorGuardadoLocalException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ErrorGuardadoLocalException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
