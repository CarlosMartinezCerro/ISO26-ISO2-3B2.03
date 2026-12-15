package es.uclm.esi.iso2.radiodiagnostico.solicitud;

public record DatosSolicitudPrueba(String dniMedico, String tipoPrueba, String prioridad, String dniPaciente) {

    public DatosSolicitudPrueba(String tipoPrueba, String prioridad) {
        this(null, tipoPrueba, prioridad, null);
    }
    public DatosSolicitudPrueba(String dniMedico, String tipoPrueba, String prioridad) {
        this(dniMedico, tipoPrueba, prioridad, null);
    }
}
