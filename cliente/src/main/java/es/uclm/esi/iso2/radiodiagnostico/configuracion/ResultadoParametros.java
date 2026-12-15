package es.uclm.esi.iso2.radiodiagnostico.configuracion;

import java.util.List;

public record ResultadoParametros(boolean correcto, String mensaje, HorarioCitacion horario,
                                  List<TipoPrueba> tiposPrueba) {

    public ResultadoParametros {
        tiposPrueba = tiposPrueba == null ? List.of() : List.copyOf(tiposPrueba);
    }
}
