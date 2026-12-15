package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.estadisticas.ClienteEstadisticasMedico;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.ResultadoEstadisticasMedico;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaEstadisticasMedico;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;

/** Implementación del controlador del CdU21 (MVC, D-007). */
public class ControladorEstadisticasMedicoImpl implements ControladorEstadisticasMedico {

    static final String MENSAJE_SIN_DNI = "Indique su DNI.";
    static final String MENSAJE_FIN_FUTURO = "La fecha de fin no puede ser posterior a hoy.";
    static final String MENSAJE_PERIODO =
            "La fecha de inicio no puede ser posterior a la fecha de fin.";
    static final String MENSAJE_SIN_CONEXION =
            "No se ha podido conectar con el servidor. Inténtelo de nuevo más tarde.";

    private final VistaEstadisticasMedico vista;
    private final ClienteEstadisticasMedico cliente;
    private final Clock reloj;

    public ControladorEstadisticasMedicoImpl(VistaEstadisticasMedico vista, ClienteEstadisticasMedico cliente) {
        this(vista, cliente, Clock.systemDefaultZone());
    }

    public ControladorEstadisticasMedicoImpl(VistaEstadisticasMedico vista, ClienteEstadisticasMedico cliente,
                                             Clock reloj) {
        this.vista = Objects.requireNonNull(vista, "La vista es obligatoria");
        this.cliente = Objects.requireNonNull(cliente, "El cliente es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    @Override
    public void consultar() {
        String dni = vista.obtenerDniMedico();
        if (dni == null || dni.isBlank()) {
            vista.mostrarError(MENSAJE_SIN_DNI);
            return;
        }
        LocalDate desde = vista.obtenerDesde();
        LocalDate hasta = vista.obtenerHasta();
        LocalDate hoy = LocalDate.now(reloj);
        if (hasta != null && hasta.isAfter(hoy)) {
            vista.mostrarError(MENSAJE_FIN_FUTURO);
            return;
        }
        LocalDate fin = hasta == null ? hoy : hasta;
        if (desde != null && desde.isAfter(fin)) {
            vista.mostrarError(MENSAJE_PERIODO);
            return;
        }
        try {
            ResultadoEstadisticasMedico resultado = cliente.consultar(dni.trim(), desde, hasta);
            if (resultado == null || resultado.mensaje() == null || resultado.mensaje().isBlank()) {
                vista.mostrarError(MENSAJE_SIN_CONEXION);
            } else if (resultado.correcto() && resultado.estadisticas() != null) {
                vista.mostrarEstadisticas(resultado.mensaje(), resultado.estadisticas());
            } else if (resultado.correcto()) {
                vista.mostrarError(MENSAJE_SIN_CONEXION);
            } else {
                vista.mostrarError(resultado.mensaje());
            }
        } catch (ErrorComunicacionException e) {
            vista.mostrarError(MENSAJE_SIN_CONEXION);
        }
    }
}
