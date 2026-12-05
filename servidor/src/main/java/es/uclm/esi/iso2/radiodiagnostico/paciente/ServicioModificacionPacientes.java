package es.uclm.esi.iso2.radiodiagnostico.paciente;

/**
 * CdU23 · Modificar paciente (RF-16): el personal administrativo consulta un paciente por su DNI
 * y modifica su nombre, apellidos, fecha de nacimiento o teléfono. El DNI no se modifica.
 * Se aplican las mismas reglas que en el alta (CdU22).
 */
public interface ServicioModificacionPacientes {

    /**
     * @param dni DNI del paciente (se ignoran los espacios de los extremos y las mayúsculas)
     * @return el paciente
     * @throws DatosInvalidosException       si falta el DNI
     * @throws PacienteNoEncontradoException si no existe ningún paciente con ese DNI
     */
    Paciente consultar(String dni);

    /**
     * @param dni   DNI del paciente que se modifica
     * @param datos datos nuevos: nombre, apellidos y fecha de nacimiento obligatorios (fecha no
     *              posterior a hoy); teléfono opcional de 9 dígitos
     * @return el paciente con los datos nuevos, ya guardado
     * @throws DatosInvalidosException       si falta un dato o no es válido
     * @throws PacienteNoEncontradoException si no existe ningún paciente con ese DNI
     */
    Paciente modificar(String dni, DatosModificacionPaciente datos);
}
