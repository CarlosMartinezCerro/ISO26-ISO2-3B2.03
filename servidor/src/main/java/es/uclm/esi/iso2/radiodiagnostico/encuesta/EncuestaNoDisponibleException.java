package es.uclm.esi.iso2.radiodiagnostico.encuesta;

/** CdU9: la cita todavía no se ha realizado (o está cancelada), así que no tiene encuesta. */
public class EncuestaNoDisponibleException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public EncuestaNoDisponibleException(String mensaje) {
        super(mensaje);
    }
}
