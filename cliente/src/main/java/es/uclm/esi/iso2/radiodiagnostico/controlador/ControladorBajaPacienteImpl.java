package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.paciente.ClienteModificacionPacientes;
import es.uclm.esi.iso2.radiodiagnostico.paciente.ClientePacientes;
import es.uclm.esi.iso2.radiodiagnostico.paciente.DatosPaciente;
import es.uclm.esi.iso2.radiodiagnostico.paciente.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.paciente.ResultadoBaja;
import es.uclm.esi.iso2.radiodiagnostico.paciente.ResultadoPaciente;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaBajaPaciente;
import java.util.Objects;

/** Controlador del caso de uso de baja de paciente. */
public class ControladorBajaPacienteImpl implements ControladorBajaPaciente {

    static final String MENSAJE_SIN_CONEXION =
            "No se ha podido conectar con el servidor. Inténtelo de nuevo más tarde.";
    static final String MENSAJE_SIN_DNI = "Indique el DNI del paciente.";
    static final String MENSAJE_BUSQUE_PRIMERO =
            "Busque primero el paciente que quiere dar de baja.";

    private final VistaBajaPaciente vista;
    private final ClienteModificacionPacientes clienteConsulta;
    private final ClientePacientes clienteBaja;
    private DatosPaciente pacienteBuscado;

    public ControladorBajaPacienteImpl(VistaBajaPaciente vista,
                                       ClienteModificacionPacientes clienteConsulta,
                                       ClientePacientes clienteBaja) {
        this.vista = Objects.requireNonNull(vista, "La vista es obligatoria");
        this.clienteConsulta = Objects.requireNonNull(clienteConsulta, "El cliente de consulta es obligatorio");
        this.clienteBaja = Objects.requireNonNull(clienteBaja, "El cliente de baja es obligatorio");
    }

    @Override
    public void buscar() {
        pacienteBuscado = null;
        vista.limpiarPaciente();
        String dni = vista.obtenerDni();
        if (dni == null) {
            vista.mostrarError(MENSAJE_SIN_DNI);
            return;
        }
        try {
            ResultadoPaciente resultado = clienteConsulta.consultar(dni);
            if (resultado == null) {
                vista.mostrarError(MENSAJE_SIN_CONEXION);
            } else if (resultado.correcto() && resultado.paciente() != null) {
                pacienteBuscado = resultado.paciente();
                vista.mostrarPaciente(pacienteBuscado);
            } else {
                vista.mostrarError(resultado.mensaje());
            }
        } catch (ErrorComunicacionException e) {
            vista.mostrarError(MENSAJE_SIN_CONEXION);
        }
    }

    @Override
    public void darDeBaja() {
        String dni = vista.obtenerDni();
        if (pacienteBuscado == null) {
            vista.mostrarError(MENSAJE_BUSQUE_PRIMERO);
            return;
        }
        if (dni == null || !dni.equalsIgnoreCase(pacienteBuscado.dni())) {
            vista.limpiarPaciente();
            pacienteBuscado = null;
            vista.mostrarError(MENSAJE_BUSQUE_PRIMERO);
            return;
        }
        if (!vista.confirmarBaja(pacienteBuscado)) {
            return;
        }

        vista.establecerEnviando(true);
        try {
            ResultadoBaja resultado = clienteBaja.darDeBaja(pacienteBuscado.dni());
            if (resultado == null) {
                vista.mostrarError(MENSAJE_SIN_CONEXION);
            } else if (resultado.correcto()) {
                vista.mostrarExito(resultado.mensaje());
                vista.limpiar();
                pacienteBuscado = null;
            } else {
                vista.mostrarError(resultado.mensaje());
            }
        } catch (ErrorComunicacionException e) {
            vista.mostrarError(MENSAJE_SIN_CONEXION);
        } finally {
            vista.establecerEnviando(false);
        }
    }
}
