package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.util.List;

/**
 * Respuesta del servidor al cliente en la consulta de solicitudes del CdU14, con la misma forma
 * que {@code ResultadoConsultaSeguimientos} del CdU11. Si no es correcta, {@code solicitudes} está vacía.
 */
public record ResultadoConsultaSolicitudes(boolean correcto, String mensaje,
                                           List<SolicitudMedico> solicitudes) {

    public ResultadoConsultaSolicitudes {
        solicitudes = solicitudes == null ? List.of() : List.copyOf(solicitudes);
    }

    public static ResultadoConsultaSolicitudes error(String mensaje) {
        return new ResultadoConsultaSolicitudes(false, mensaje, List.of());
    }
}
