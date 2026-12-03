package es.uclm.esi.iso2.radiodiagnostico.solicitud;

public class SolicitudAjenaException extends RuntimeException {
    public SolicitudAjenaException() {
        super("La solicitud no pertenece al médico indicado.");
    }
}
