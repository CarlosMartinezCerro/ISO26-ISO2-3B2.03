package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.util.List;

/** Respuesta del servidor en el CdU31: resultado, mensaje, agenda (si la hay) y sus huecos. */
public record ResultadoHuecosAgenda(boolean correcto, String mensaje, AgendaMedico agenda, List<Hueco> huecos) {

    public ResultadoHuecosAgenda {
        huecos = huecos == null ? List.of() : List.copyOf(huecos);
    }
}
