package es.uclm.esi.iso2.radiodiagnostico.solicitud;

public record DatosSolicitudPrueba(String dniMedico, String tipoPrueba, String prioridad) {

    public DatosSolicitudPrueba(String tipoPrueba, String prioridad) {
        this(null, tipoPrueba, prioridad);
    }
}
