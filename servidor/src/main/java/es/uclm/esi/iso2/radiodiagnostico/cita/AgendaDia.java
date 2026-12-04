package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.util.List;

/** La agenda de un médico para un día junto con las citas que caen dentro de ella (CdU28). */
public record AgendaDia(AgendaMedico agenda, List<Cita> citas) {

    public AgendaDia {
        citas = citas == null ? List.of() : List.copyOf(citas);
    }
}
