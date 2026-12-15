package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import java.util.List;

public record ResultadoConsultaPrioridades(boolean correcto, String mensaje, List<SolicitudPrueba> solicitudes) {

    public ResultadoConsultaPrioridades {
        solicitudes = solicitudes == null ? List.of() : List.copyOf(solicitudes);
    }
}
