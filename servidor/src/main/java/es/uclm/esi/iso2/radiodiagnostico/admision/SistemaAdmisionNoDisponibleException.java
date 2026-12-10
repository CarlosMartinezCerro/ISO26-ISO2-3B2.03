package es.uclm.esi.iso2.radiodiagnostico.admision;

/** CdU37: el sistema de admisión del hospital (RF-27) no responde; no se guarda nada (503). */
public class SistemaAdmisionNoDisponibleException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public SistemaAdmisionNoDisponibleException(String mensaje) {
        super(mensaje);
    }

    public SistemaAdmisionNoDisponibleException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
