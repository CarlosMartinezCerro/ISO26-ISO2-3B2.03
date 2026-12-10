package es.uclm.esi.iso2.radiodiagnostico.admision;

/** CdU37: el paciente ya tiene registrada la admisión de esa cita (409). */
public class AdmisionYaRegistradaException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public AdmisionYaRegistradaException(String mensaje) {
        super(mensaje);
    }
}
