package es.uclm.esi.iso2.radiodiagnostico.paciente;

/** El paciente no se puede eliminar porque existen datos relacionados que lo referencian. */
public class PacienteConDatosAsociadosException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public PacienteConDatosAsociadosException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
