package es.uclm.esi.iso2.radiodiagnostico.encuesta;

/** CdU9: el paciente ya respondió la encuesta de esa cita. */
public class EncuestaYaRespondidaException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public EncuestaYaRespondidaException(String mensaje) {
        super(mensaje);
    }
}
