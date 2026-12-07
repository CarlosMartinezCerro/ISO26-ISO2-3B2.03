package es.uclm.esi.iso2.radiodiagnostico.rol;

/** CdU34 · Los datos del rol o de sus permisos no son válidos (400). */
public class DatosRolInvalidosException extends RuntimeException {

    public DatosRolInvalidosException(String mensaje) {
        super(mensaje);
    }
}
