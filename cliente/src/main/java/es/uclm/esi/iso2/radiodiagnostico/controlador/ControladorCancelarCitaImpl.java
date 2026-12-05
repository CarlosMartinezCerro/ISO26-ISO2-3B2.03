package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteCancelacionCitas;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosCancelacionCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoCancelacion;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaCancelarCita;
import java.util.Objects;

public class ControladorCancelarCitaImpl implements ControladorCancelarCita {

    static final String MENSAJE_SIN_CONEXION =
            "No se ha podido conectar con el servidor. Inténtelo de nuevo más tarde.";
    static final String MENSAJE_DATOS_INCOMPLETOS = "Indique el código de la cita y el motivo de la cancelación.";

    private final VistaCancelarCita vista;
    private final ClienteCancelacionCitas cliente;

    public ControladorCancelarCitaImpl(VistaCancelarCita vista, ClienteCancelacionCitas cliente) {
        this.vista = Objects.requireNonNull(vista, "La vista es obligatoria");
        this.cliente = Objects.requireNonNull(cliente, "El cliente es obligatorio");
    }

    @Override
    public void cancelarCita() {
        DatosCancelacionCita datos = vista.obtenerDatos();
        if (datos == null) {
            vista.mostrarError(MENSAJE_DATOS_INCOMPLETOS);
            return;
        }
        // Cancelar no se puede deshacer: se pide confirmación antes de llamar al servidor.
        if (!vista.confirmarCancelacion(datos.idCita())) {
            return;
        }
        try {
            ResultadoCancelacion resultado = cliente.cancelarCita(datos);
            if (resultado == null) {
                // Sin resultado no se sabe qué ha pasado; se trata como un fallo de conexión.
                vista.mostrarError(MENSAJE_SIN_CONEXION);
            } else if (resultado.correcto()) {
                vista.mostrarExito(resultado.mensaje());
                vista.limpiar();
            } else {
                vista.mostrarError(resultado.mensaje());
            }
        } catch (ErrorComunicacionException e) {
            vista.mostrarError(MENSAJE_SIN_CONEXION);
        }
    }
}
