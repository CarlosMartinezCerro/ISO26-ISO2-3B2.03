package es.uclm.esi.iso2.radiodiagnostico.cita;

public class DatosConsultaInvalidosException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DatosConsultaInvalidosException(String mensaje) {
        super(mensaje);
    }
}
