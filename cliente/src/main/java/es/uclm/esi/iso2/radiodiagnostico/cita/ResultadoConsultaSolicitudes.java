package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.util.List;

public record ResultadoConsultaSolicitudes(boolean correcto, String mensaje, List<SolicitudMedico> solicitudes) {

    public ResultadoConsultaSolicitudes {
        solicitudes = solicitudes == null ? List.of() : List.copyOf(solicitudes);
    }
}
