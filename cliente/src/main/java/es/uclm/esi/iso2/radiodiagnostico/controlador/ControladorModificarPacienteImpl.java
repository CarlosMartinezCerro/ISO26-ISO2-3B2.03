package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.paciente.ClienteModificacionPacientes;
import es.uclm.esi.iso2.radiodiagnostico.paciente.DatosModificacionPaciente;
import es.uclm.esi.iso2.radiodiagnostico.paciente.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.paciente.ResultadoPaciente;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaModificarPaciente;
import java.util.Objects;

/**
 * CdU23 · Modificar paciente (MVC, D-007). Recuerda qué paciente se ha buscado: solo se guardan
 * cambios de ese paciente, y si el usuario cambia el DNI tiene que volver a buscar.
 */
public class ControladorModificarPacienteImpl implements ControladorModificarPaciente {

    static final String MENSAJE_SIN_CONEXION =
            "No se ha podido conectar con el servidor. Inténtelo de nuevo más tarde.";
    static final String MENSAJE_SIN_DNI = "Indique el DNI del paciente.";
    static final String MENSAJE_BUSQUE_PRIMERO = "Busque primero el paciente que quiere modificar.";
    static final String MENSAJE_DATOS_INCOMPLETOS =
            "Indique el nombre, los apellidos y una fecha de nacimiento válida (dd/mm/aaaa).";

    private final VistaModificarPaciente vista;
    private final ClienteModificacionPacientes cliente;
    private String dniBuscado;

    public ControladorModificarPacienteImpl(VistaModificarPaciente vista, ClienteModificacionPacientes cliente) {
        this.vista = Objects.requireNonNull(vista, "La vista es obligatoria");
        this.cliente = Objects.requireNonNull(cliente, "El cliente es obligatorio");
    }

    @Override
    public void buscar() {
        dniBuscado = null;
        String dni = vista.obtenerDni();
        if (dni == null) {
            vista.mostrarError(MENSAJE_SIN_DNI);
            return;
        }
        try {
            ResultadoPaciente resultado = cliente.consultar(dni);
            if (resultado == null) {
                vista.mostrarError(MENSAJE_SIN_CONEXION);
            } else if (resultado.correcto() && resultado.paciente() != null) {
                dniBuscado = dni;
                vista.mostrarPaciente(resultado.paciente());
            } else {
                vista.mostrarError(resultado.mensaje());
            }
        } catch (ErrorComunicacionException e) {
            vista.mostrarError(MENSAJE_SIN_CONEXION);
        }
    }

    @Override
    public void guardar() {
        String dni = vista.obtenerDni();
        if (dniBuscado == null || dni == null || !dni.equalsIgnoreCase(dniBuscado)) {
            vista.mostrarError(MENSAJE_BUSQUE_PRIMERO);
            return;
        }
        DatosModificacionPaciente datos = vista.obtenerDatos();
        if (datos == null) {
            vista.mostrarError(MENSAJE_DATOS_INCOMPLETOS);
            return;
        }
        try {
            ResultadoPaciente resultado = cliente.modificar(dniBuscado, datos);
            if (resultado == null) {
                vista.mostrarError(MENSAJE_SIN_CONEXION);
            } else if (resultado.correcto()) {
                vista.mostrarExito(resultado.mensaje());
            } else {
                if (resultado.noEncontrado()) {
                    // El paciente ya no existe: hay que volver a buscar.
                    dniBuscado = null;
                }
                vista.mostrarError(resultado.mensaje());
            }
        } catch (ErrorComunicacionException e) {
            vista.mostrarError(MENSAJE_SIN_CONEXION);
        }
    }
}
