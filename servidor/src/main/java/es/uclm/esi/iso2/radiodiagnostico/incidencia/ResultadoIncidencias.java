package es.uclm.esi.iso2.radiodiagnostico.incidencia;

import java.util.List;

/** Respuesta del CdU8: si ha ido bien, el mensaje para el paciente y las incidencias (la nueva o su lista). */
public record ResultadoIncidencias(boolean correcto, String mensaje, List<Incidencia> incidencias) {

    public ResultadoIncidencias {
        incidencias = incidencias == null ? List.of() : List.copyOf(incidencias);
    }

    public static ResultadoIncidencias error(String mensaje) {
        return new ResultadoIncidencias(false, mensaje, List.of());
    }
}
