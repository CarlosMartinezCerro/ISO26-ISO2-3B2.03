package es.uclm.esi.iso2.radiodiagnostico.admision;

/** CdU37: la cita existe pero no se puede admitir: no es de hoy o no está ASIGNADA ni CONFIRMADA (409). */
public class CitaNoAdmisibleException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public CitaNoAdmisibleException(String mensaje) {
        super(mensaje);
    }
}
