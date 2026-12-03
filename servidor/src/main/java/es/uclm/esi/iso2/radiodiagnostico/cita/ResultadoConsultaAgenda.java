package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.util.List;

/**
 * Respuesta del servidor al cliente en la consulta de la agenda del CdU14, con la misma forma
 * que {@code ResultadoConsultaSeguimientos} del CdU11. Si no es correcta, {@code citas} está vacía.
 */
public record ResultadoConsultaAgenda(boolean correcto, String mensaje, List<Cita> citas) {

    public ResultadoConsultaAgenda {
        citas = citas == null ? List.of() : List.copyOf(citas);
    }

    public static ResultadoConsultaAgenda error(String mensaje) {
        return new ResultadoConsultaAgenda(false, mensaje, List.of());
    }
}
