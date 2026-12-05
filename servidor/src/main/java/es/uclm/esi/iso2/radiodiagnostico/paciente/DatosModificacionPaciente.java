package es.uclm.esi.iso2.radiodiagnostico.paciente;

import java.time.LocalDate;

/**
 * CdU23: datos nuevos del paciente (cuerpo JSON de {@code PUT /pacientes/{dni}}).
 * El DNI va en la ruta y no se puede modificar.
 */
public record DatosModificacionPaciente(String nombre, String apellidos,
                                        LocalDate fechaNacimiento, String telefono) {
}
