package es.uclm.esi.iso2.radiodiagnostico.estadisticas;

/** CdU21: falta el médico o el periodo pedido no es válido. */
public class DatosEstadisticasInvalidosException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DatosEstadisticasInvalidosException(String mensaje) {
        super(mensaje);
    }
}
