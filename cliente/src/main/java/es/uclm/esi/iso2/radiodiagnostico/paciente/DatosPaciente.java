package es.uclm.esi.iso2.radiodiagnostico.paciente;

import java.time.LocalDate;

/** CdU23: datos actuales de un paciente, tal como los devuelve el servidor. */
public record DatosPaciente(String dni, String nombre, String apellidos,
                            LocalDate fechaNacimiento, String telefono) {
}
