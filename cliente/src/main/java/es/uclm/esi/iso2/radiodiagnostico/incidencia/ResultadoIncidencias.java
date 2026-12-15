package es.uclm.esi.iso2.radiodiagnostico.incidencia;

import java.util.List;

/** Respuesta del servidor en el CdU8: resultado, mensaje y las incidencias (la nueva o la lista del paciente). */
public record ResultadoIncidencias(boolean correcto, String mensaje, List<Incidencia> incidencias) {

    public ResultadoIncidencias {
        incidencias = incidencias == null ? List.of() : List.copyOf(incidencias);
    }
}
