package es.uclm.esi.iso2.radiodiagnostico.solicitud;

public class RepeticionNoEncontradaException extends RuntimeException {
    public RepeticionNoEncontradaException() {
        super("No se encontró la repetición de seguimiento.");
    }
}
