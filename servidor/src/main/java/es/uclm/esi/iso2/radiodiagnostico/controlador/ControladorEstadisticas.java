package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.estadisticas.Estadisticas;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.ResultadoEstadisticas;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.ServicioEstadisticas;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ControladorEstadisticas {

    static final String ERROR_ESTADISTICAS =
            "No se han podido generar las estadísticas. Inténtelo de nuevo más tarde.";
    private static final Logger LOGGER = LoggerFactory.getLogger(ControladorEstadisticas.class);

    private final ServicioEstadisticas servicio;

    public ControladorEstadisticas(ServicioEstadisticas servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de estadísticas es obligatorio");
    }

    public ResultadoEstadisticas getEstadisticas() {
        try {
            Estadisticas estadisticas = servicio.getEstadisticas();
            String mensaje = estadisticas.avisos() == null || estadisticas.avisos().isEmpty()
                    ? "Estadísticas generadas."
                    : "Estadísticas generadas con avisos.";
            return new ResultadoEstadisticas(true, mensaje, estadisticas);
        } catch (RuntimeException e) {
            LOGGER.error(ERROR_ESTADISTICAS, e);
            return ResultadoEstadisticas.error(ERROR_ESTADISTICAS);
        }
    }
}
