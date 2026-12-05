package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.util.List;

/** Respuesta del servidor en el CdU28: resultado, mensaje, agenda (si la hay) y sus citas. */
public record ResultadoAgendaMedico(boolean correcto, String mensaje, AgendaMedico agenda,
                                    List<CitaPaciente> citas) {

    public ResultadoAgendaMedico {
        citas = citas == null ? List.of() : List.copyOf(citas);
    }
}
