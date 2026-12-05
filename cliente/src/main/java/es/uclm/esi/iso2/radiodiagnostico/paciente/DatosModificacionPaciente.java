package es.uclm.esi.iso2.radiodiagnostico.paciente;

import java.time.LocalDate;

/** CdU23: datos nuevos del paciente. El DNI va aparte porque no se puede modificar. */
public record DatosModificacionPaciente(String nombre, String apellidos,
                                        LocalDate fechaNacimiento, String telefono) {
}
