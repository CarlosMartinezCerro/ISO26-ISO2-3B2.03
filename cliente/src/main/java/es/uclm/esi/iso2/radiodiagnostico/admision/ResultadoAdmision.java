package es.uclm.esi.iso2.radiodiagnostico.admision;

import java.util.List;

/** Respuesta del servidor en el CdU37: resultado, mensaje, admisión registrada y admisiones del día. */
public record ResultadoAdmision(boolean correcto, String mensaje, Admision admision, List<Admision> admisiones) {

    public ResultadoAdmision {
        admisiones = admisiones == null ? List.of() : List.copyOf(admisiones);
    }
}
