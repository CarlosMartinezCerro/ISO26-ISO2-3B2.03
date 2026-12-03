package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.util.List;

public record ResultadoConsultaAgenda(boolean correcto, String mensaje, List<CitaPaciente> citas) {

    public ResultadoConsultaAgenda {
        citas = citas == null ? List.of() : List.copyOf(citas);
    }
}
