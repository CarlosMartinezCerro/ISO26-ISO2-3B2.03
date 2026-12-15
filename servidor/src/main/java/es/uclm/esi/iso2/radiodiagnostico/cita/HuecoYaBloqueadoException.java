package es.uclm.esi.iso2.radiodiagnostico.cita;

/** CdU31: El hueco ya está bloqueado (409). */
public class HuecoYaBloqueadoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public HuecoYaBloqueadoException(String mensaje) {
        super(mensaje);
    }
}
