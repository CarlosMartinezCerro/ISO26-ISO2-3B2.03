package es.uclm.esi.iso2.radiodiagnostico.incidencia;

/** CdU8: falta un dato de la incidencia o no es válido (400). */
public class DatosIncidenciaInvalidosException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DatosIncidenciaInvalidosException(String mensaje) {
        super(mensaje);
    }
}
