package es.uclm.esi.iso2.radiodiagnostico.informe;

/**
 * CdU40 (D-032): la imagen no se ha podido guardar en el fichero local. El mensaje ya está redactado para el
 * usuario (ruta y motivo); la causa original queda en {@link #getCause()}.
 */
public class ErrorGuardadoImagenLocalException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ErrorGuardadoImagenLocalException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
