package es.uclm.esi.iso2.radiodiagnostico.cita;

/** CdU31: Datos del hueco incorrectos (400). */
public class DatosHuecoInvalidosException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DatosHuecoInvalidosException(String mensaje) {
        super(mensaje);
    }
}
