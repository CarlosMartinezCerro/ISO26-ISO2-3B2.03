package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import java.util.List;

/**
 * Respuesta del servidor al cliente en la consulta del CdU30, con la misma forma que
 * {@code ResultadoConsultaSolicitudes} del CdU14. Si no es correcta, {@code solicitudes} está vacía.
 */
public record ResultadoConsultaPrioridades(boolean correcto, String mensaje, List<SolicitudPrueba> solicitudes) {

    public ResultadoConsultaPrioridades {
        solicitudes = solicitudes == null ? List.of() : List.copyOf(solicitudes);
    }

    public static ResultadoConsultaPrioridades error(String mensaje) {
        return new ResultadoConsultaPrioridades(false, mensaje, List.of());
    }
}
