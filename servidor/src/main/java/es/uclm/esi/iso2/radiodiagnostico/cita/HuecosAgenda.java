package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.util.List;

/** CdU31: la agenda de un médico para un día con todos sus huecos, ordenados por hora. */
public record HuecosAgenda(AgendaMedico agenda, List<Hueco> huecos) {

    public HuecosAgenda {
        huecos = huecos == null ? List.of() : List.copyOf(huecos);
    }
}
