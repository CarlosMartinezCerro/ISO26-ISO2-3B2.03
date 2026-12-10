package es.uclm.esi.iso2.radiodiagnostico.admision;

/** CdU37: faltan datos de la admisión o no tienen el formato correcto (400). */
public class DatosAdmisionInvalidosException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DatosAdmisionInvalidosException(String mensaje) {
        super(mensaje);
    }
}
