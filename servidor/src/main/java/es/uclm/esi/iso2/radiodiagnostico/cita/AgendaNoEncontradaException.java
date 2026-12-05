package es.uclm.esi.iso2.radiodiagnostico.cita;

/** CdU28: El médico no tiene agenda ese día (404). */
public class AgendaNoEncontradaException extends RuntimeException {

    public AgendaNoEncontradaException(String mensaje) {
        super(mensaje);
    }
}
