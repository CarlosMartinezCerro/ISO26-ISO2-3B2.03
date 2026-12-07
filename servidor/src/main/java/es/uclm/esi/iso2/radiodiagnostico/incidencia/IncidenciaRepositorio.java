package es.uclm.esi.iso2.radiodiagnostico.incidencia;

import java.util.List;

/** Persistencia de las incidencias (CdU8). */
public interface IncidenciaRepositorio {

    /** Devuelve un código nuevo, distinto de todos los anteriores ({@code INC-1}, {@code INC-2}...). */
    String nuevoId();

    void guardar(Incidencia incidencia);

    /** Incidencias de un paciente, en el orden en que se guardaron. */
    List<Incidencia> buscarPorPaciente(String dniPaciente);
}
