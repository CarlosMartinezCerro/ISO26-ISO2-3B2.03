package es.uclm.esi.iso2.radiodiagnostico.paciente;

import java.util.Optional;

public interface PacienteRepositorio {

    void guardar(Paciente paciente);

    Optional<Paciente> buscarPorDni(String dni);

    /**
     * CdU23: sustituye los datos del paciente con el mismo DNI.
     *
     * @throws PacienteNoEncontradoException si no existe ningún paciente con ese DNI
     */
    void actualizar(Paciente paciente);
}
