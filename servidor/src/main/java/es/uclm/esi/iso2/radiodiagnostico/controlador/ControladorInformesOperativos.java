package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.informeoperativo.DatosInformeInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.informeoperativo.InformeOperativo;
import es.uclm.esi.iso2.radiodiagnostico.informeoperativo.ResultadoInformeOperativo;
import es.uclm.esi.iso2.radiodiagnostico.informeoperativo.ServicioInformesOperativos;
import java.util.Objects;

/**
 * Controlador del servidor para el CdU32 · Generar informes operativos. Convierte las excepciones del modelo en
 * una respuesta con el código HTTP que corresponde (D-026): 200, 400 o 500, como el CdU34 (D-024).
 */
public class ControladorInformesOperativos {

    /** Respuesta del controlador: el código HTTP y el cuerpo. No depende de Javalin para poder probarla sola. */
    public record Respuesta(int codigo, ResultadoInformeOperativo resultado) {
    }

    static final int OK = 200;
    static final int PETICION_INCORRECTA = 400;
    static final int ERROR_SERVIDOR = 500;

    static final String ERROR_INTERNO = "No se ha podido generar el informe. Inténtelo de nuevo más tarde.";

    private final ServicioInformesOperativos servicio;

    public ControladorInformesOperativos(ServicioInformesOperativos servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de informes operativos es obligatorio");
    }

    public Respuesta generar(String desde, String hasta) {
        try {
            InformeOperativo informe = servicio.generar(desde, hasta);
            String mensaje = "Informe del " + informe.desde() + " al " + informe.hasta() + ": "
                    + informe.agendas().size() + " agenda(s), " + informe.citas() + " cita(s) y "
                    + informe.cancelaciones() + " cancelación(es).";
            return new Respuesta(OK, new ResultadoInformeOperativo(true, mensaje, informe));
        } catch (DatosInformeInvalidosException e) {
            return new Respuesta(PETICION_INCORRECTA, ResultadoInformeOperativo.error(e.getMessage()));
        } catch (RuntimeException e) {
            // Fallo de un repositorio u otro imprevisto: mensaje genérico, sin detalles internos.
            return new Respuesta(ERROR_SERVIDOR, ResultadoInformeOperativo.error(ERROR_INTERNO));
        }
    }
}
