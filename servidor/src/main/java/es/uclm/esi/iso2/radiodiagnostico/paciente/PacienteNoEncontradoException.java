package es.uclm.esi.iso2.radiodiagnostico.paciente;

/** CdU23: no existe ningún paciente con el DNI indicado. */
public class PacienteNoEncontradoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public PacienteNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
