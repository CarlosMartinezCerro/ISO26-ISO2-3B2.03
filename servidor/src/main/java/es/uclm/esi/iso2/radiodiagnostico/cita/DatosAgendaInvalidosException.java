package es.uclm.esi.iso2.radiodiagnostico.cita;

/** CdU28: Datos de la agenda incorrectos (400). */
public class DatosAgendaInvalidosException extends RuntimeException {

    public DatosAgendaInvalidosException(String mensaje) {
        super(mensaje);
    }
}
