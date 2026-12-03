package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteCancelacionCitasPaciente;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosCancelacionCitaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.cita.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoCancelacion;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaCancelarCitaPaciente;
import java.util.Objects;

/** CdU4 · Cancelar cita (MVC, D-007): decide qué muestra la vista según la respuesta del servidor. */
public class ControladorCancelarCitaPacienteImpl implements ControladorCancelarCitaPaciente {

    static final String MENSAJE_SIN_CONEXION =
            "No se ha podido conectar con el servidor. Inténtelo de nuevo más tarde.";
    static final String MENSAJE_DATOS_INCOMPLETOS =
            "Indique el código de la cita, su DNI y el motivo de la cancelación.";

    private final VistaCancelarCitaPaciente vista;
    private final ClienteCancelacionCitasPaciente cliente;

    public ControladorCancelarCitaPacienteImpl(VistaCancelarCitaPaciente vista,
                                               ClienteCancelacionCitasPaciente cliente) {
        this.vista = Objects.requireNonNull(vista, "La vista es obligatoria");
        this.cliente = Objects.requireNonNull(cliente, "El cliente es obligatorio");
    }

    @Override
    public void cancelarCita() {
        DatosCancelacionCitaPaciente datos = vista.obtenerDatos();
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
