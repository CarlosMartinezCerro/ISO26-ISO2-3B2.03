package es.uclm.esi.iso2.radiodiagnostico.cita;

/**
 * PX-3 del CdU28, cerrado en el CdU31 (D-027): la cita caería en un hueco bloqueado.
 * Hereda de {@link HuecoOcupadoException} para que el CdU25 y el CdU26 respondan con el mismo 409
 * sin tocar sus controladores.
 */
public class HuecoBloqueadoException extends HuecoOcupadoException {

    private static final long serialVersionUID = 1L;

    public HuecoBloqueadoException(String mensaje) {
        super(mensaje);
    }
}
