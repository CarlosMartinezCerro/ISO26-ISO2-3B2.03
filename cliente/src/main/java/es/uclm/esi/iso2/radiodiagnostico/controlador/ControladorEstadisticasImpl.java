package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.estadisticas.ClienteEstadisticas;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.ResultadoEstadisticas;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaEstadisticas;
import java.util.Objects;

public class ControladorEstadisticasImpl implements ControladorEstadisticas {

    static final String MENSAJE_SIN_CONEXION =
            "No se ha podido conectar con el servidor. Inténtelo de nuevo más tarde.";

    private final VistaEstadisticas vista;
    private final ClienteEstadisticas cliente;

    public ControladorEstadisticasImpl(VistaEstadisticas vista, ClienteEstadisticas cliente) {
        this.vista = Objects.requireNonNull(vista, "La vista es obligatoria");
        this.cliente = Objects.requireNonNull(cliente, "El cliente es obligatorio");
    }

    @Override
    public void cargarEstadisticas() {
        vista.mostrarCargando(true);
        try {
            ResultadoEstadisticas resultado = cliente.getEstadisticas();
            if (resultado == null) {
                vista.mostrarError(MENSAJE_SIN_CONEXION);
            } else if (resultado.correcto() && resultado.estadisticas() != null) {
                vista.mostrarEstadisticas(resultado.estadisticas());
            } else {
                String mensaje = resultado.mensaje();
                vista.mostrarError(mensaje == null || mensaje.isBlank() ? MENSAJE_SIN_CONEXION : mensaje);
            }
        } catch (ErrorComunicacionException e) {
            vista.mostrarError(MENSAJE_SIN_CONEXION);
        } finally {
            vista.mostrarCargando(false);
        }
    }
}
