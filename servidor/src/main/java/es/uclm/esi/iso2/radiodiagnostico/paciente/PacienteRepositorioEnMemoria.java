package es.uclm.esi.iso2.radiodiagnostico.paciente;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class PacienteRepositorioEnMemoria implements PacienteRepositorio {

    private final Map<String, Paciente> pacientes = new HashMap<>();

    @Override
    public void guardar(Paciente paciente) {
        pacientes.put(paciente.dni(), paciente);
    }

    @Override
    public Optional<Paciente> buscarPorDni(String dni) {
        return Optional.ofNullable(pacientes.get(dni));
    }

    @Override
    public void actualizar(Paciente paciente) {
        Objects.requireNonNull(paciente, "El paciente es obligatorio");
        if (pacientes.replace(paciente.dni(), paciente) == null) {
            throw new PacienteNoEncontradoException(
                    "No existe ningún paciente con el DNI " + paciente.dni() + ".");
        }
    }

    @Override
    public boolean eliminar(String dni) {
        Objects.requireNonNull(dni, "El DNI es obligatorio");
        return pacientes.remove(dni) != null;
    }

    @Override
    public int contar() {
        return pacientes.size();
    }
}
