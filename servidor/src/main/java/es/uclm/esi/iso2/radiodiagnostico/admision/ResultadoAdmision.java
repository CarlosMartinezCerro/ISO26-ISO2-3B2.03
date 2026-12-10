package es.uclm.esi.iso2.radiodiagnostico.admision;

import java.util.List;

/**
 * Respuesta del CdU37: si ha ido bien, el mensaje para el usuario, la admisión registrada (si procede)
 * y las admisiones del día (si procede). Mismo formato que el resto de casos de uso (D-021).
 */
public record ResultadoAdmision(boolean correcto, String mensaje, Admision admision, List<Admision> admisiones) {

    public ResultadoAdmision {
        admisiones = admisiones == null ? List.of() : List.copyOf(admisiones);
    }

    public static ResultadoAdmision error(String mensaje) {
        return new ResultadoAdmision(false, mensaje, null, List.of());
    }
}
