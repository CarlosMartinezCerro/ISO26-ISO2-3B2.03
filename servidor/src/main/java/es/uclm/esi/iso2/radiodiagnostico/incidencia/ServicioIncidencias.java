package es.uclm.esi.iso2.radiodiagnostico.incidencia;

import java.util.List;

/** CdU8 · Comunicar incidencia (RF-05). Reglas en D-023. */
public interface ServicioIncidencias {

    /** Longitud máxima de la descripción, sin contar los espacios de los extremos. */
    int LONGITUD_MAXIMA_DESCRIPCION = 500;

    /** Registra una incidencia nueva del paciente y la devuelve con su código. */
    Incidencia comunicarIncidencia(String dniPaciente, String tipo, String descripcion, String idCita);

    /** Incidencias del paciente, de la más reciente a la más antigua. */
    List<Incidencia> consultarIncidencias(String dniPaciente);
}
