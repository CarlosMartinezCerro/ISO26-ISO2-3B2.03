package es.uclm.esi.iso2.radiodiagnostico.cita;

public class FueraDeHorarioException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public FueraDeHorarioException(String mensaje) {
        super(mensaje);
    }
}
