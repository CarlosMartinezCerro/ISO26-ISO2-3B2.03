package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.util.List;

/** Respuesta del CdU28: si ha ido bien, el mensaje para el usuario y la agenda con sus citas (si procede). */
public record ResultadoAgendaMedico(boolean correcto, String mensaje, AgendaMedico agenda, List<Cita> citas) {

    public ResultadoAgendaMedico {
        citas = citas == null ? List.of() : List.copyOf(citas);
    }

    public static ResultadoAgendaMedico error(String mensaje) {
        return new ResultadoAgendaMedico(false, mensaje, null, List.of());
    }
}
