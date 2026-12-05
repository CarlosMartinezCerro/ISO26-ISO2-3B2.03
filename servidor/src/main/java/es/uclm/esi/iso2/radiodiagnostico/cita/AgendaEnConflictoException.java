package es.uclm.esi.iso2.radiodiagnostico.cita;

/** CdU28: La agenda choca con otra agenda o deja fuera citas activas (409). */
public class AgendaEnConflictoException extends RuntimeException {

    public AgendaEnConflictoException(String mensaje) {
        super(mensaje);
    }
}
