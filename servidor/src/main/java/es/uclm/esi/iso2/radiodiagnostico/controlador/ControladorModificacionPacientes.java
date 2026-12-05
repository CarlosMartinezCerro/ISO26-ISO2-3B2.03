package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.paciente.DatosInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.paciente.DatosModificacionPaciente;
import es.uclm.esi.iso2.radiodiagnostico.paciente.Paciente;
import es.uclm.esi.iso2.radiodiagnostico.paciente.PacienteNoEncontradoException;
import es.uclm.esi.iso2.radiodiagnostico.paciente.ResultadoPaciente;
import es.uclm.esi.iso2.radiodiagnostico.paciente.ServicioModificacionPacientes;
import java.util.Objects;

/** CdU23 · Modificar paciente: traduce el resultado del servicio en un {@link ResultadoPaciente}. */
public class ControladorModificacionPacientes {

    static final String ERROR_INTERNO =
            "No se ha podido completar la operación con el paciente. Inténtelo de nuevo más tarde.";

    private final ServicioModificacionPacientes servicio;

    public ControladorModificacionPacientes(ServicioModificacionPacientes servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de pacientes es obligatorio");
    }

    public ResultadoPaciente consultar(String dni) {
        try {
            Paciente paciente = servicio.consultar(dni);
            return new ResultadoPaciente(true, false, "Paciente " + nombreCompleto(paciente) + ".", paciente);
        } catch (PacienteNoEncontradoException e) {
            return new ResultadoPaciente(false, true, e.getMessage(), null);
        } catch (DatosInvalidosException e) {
            return new ResultadoPaciente(false, false, e.getMessage(), null);
        } catch (RuntimeException e) {
            // Fallo de persistencia: no se muestran detalles internos al cliente.
            return new ResultadoPaciente(false, false, ERROR_INTERNO, null);
        }
    }

    public ResultadoPaciente modificar(String dni, DatosModificacionPaciente datos) {
        try {
            Paciente paciente = servicio.modificar(dni, datos);
            return new ResultadoPaciente(true, false, "Datos del paciente " + nombreCompleto(paciente)
                    + " (DNI " + paciente.dni() + ") modificados.", paciente);
        } catch (PacienteNoEncontradoException e) {
            return new ResultadoPaciente(false, true, e.getMessage(), null);
        } catch (DatosInvalidosException e) {
            return new ResultadoPaciente(false, false, e.getMessage(), null);
        } catch (RuntimeException e) {
            return new ResultadoPaciente(false, false, ERROR_INTERNO, null);
        }
    }

    private static String nombreCompleto(Paciente paciente) {
        return paciente.nombre() + " " + paciente.apellidos();
    }
}
