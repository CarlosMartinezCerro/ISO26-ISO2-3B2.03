package es.uclm.esi.iso2.radiodiagnostico.configuracion;

import java.util.List;

/** Respuesta de {@code GET /parametros} (CdU33). Si no es correcta, el horario es null y la lista está vacía. */
public record ResultadoParametros(boolean correcto, String mensaje, HorarioCitacion horario,
                                  List<TipoPrueba> tiposPrueba) {

    public ResultadoParametros {
        tiposPrueba = tiposPrueba == null ? List.of() : List.copyOf(tiposPrueba);
    }

    public static ResultadoParametros error(String mensaje) {
        return new ResultadoParametros(false, mensaje, null, List.of());
    }
}
