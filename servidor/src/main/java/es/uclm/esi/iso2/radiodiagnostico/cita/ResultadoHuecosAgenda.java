package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.util.List;

/** Respuesta del CdU31: si ha ido bien, el mensaje para el usuario, la agenda y sus huecos (si procede). */
public record ResultadoHuecosAgenda(boolean correcto, String mensaje, AgendaMedico agenda, List<Hueco> huecos) {

    public ResultadoHuecosAgenda {
        huecos = huecos == null ? List.of() : List.copyOf(huecos);
    }

    public static ResultadoHuecosAgenda error(String mensaje) {
        return new ResultadoHuecosAgenda(false, mensaje, null, List.of());
    }
}
