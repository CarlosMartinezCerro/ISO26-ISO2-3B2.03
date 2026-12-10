package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.estadisticas.DatosEstadisticasInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.EstadisticasSolicitudesMedico;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.ResultadoEstadisticasMedico;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.ServicioEstadisticasMedico;
import es.uclm.esi.iso2.radiodiagnostico.prueba.UsuarioNoMedicoException;
import java.time.LocalDate;
import java.util.Objects;

/** CdU21: traduce el resultado del servicio en un {@link ResultadoEstadisticasMedico}. */
public class ControladorEstadisticasMedico {

    static final String ERROR_INTERNO =
            "No se han podido calcular las estadísticas. Inténtelo de nuevo más tarde.";
    static final String SIN_SOLICITUDES = "No tiene solicitudes en el periodo elegido.";
    static final String CORRECTO = "Estadísticas de sus solicitudes.";

    private final ServicioEstadisticasMedico servicio;

    public ControladorEstadisticasMedico(ServicioEstadisticasMedico servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de estadísticas es obligatorio");
    }

    public ResultadoEstadisticasMedico consultar(String dniMedico, LocalDate desde, LocalDate hasta) {
        try {
            EstadisticasSolicitudesMedico e = servicio.consultar(dniMedico, desde, hasta);
            return new ResultadoEstadisticasMedico(true, e.solicitudes() == 0 ? SIN_SOLICITUDES : CORRECTO, e);
        } catch (DatosEstadisticasInvalidosException | UsuarioNoMedicoException e) {
            return new ResultadoEstadisticasMedico(false, e.getMessage(), null);
        } catch (RuntimeException e) {
            return new ResultadoEstadisticasMedico(false, ERROR_INTERNO, null);
        }
    }
}
