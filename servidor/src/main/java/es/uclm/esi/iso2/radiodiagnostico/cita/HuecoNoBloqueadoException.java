package es.uclm.esi.iso2.radiodiagnostico.cita;

/** CdU31: El hueco no está bloqueado, no se puede desbloquear (409). */
public class HuecoNoBloqueadoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public HuecoNoBloqueadoException(String mensaje) {
        super(mensaje);
    }
}
