package es.uclm.esi.iso2.radiodiagnostico.incidencia;

/**
 * Acceso del cliente a las incidencias (CdU8).
 * Lanza {@link ErrorComunicacionException} si no se puede hablar con el servidor.
 */
public interface ClienteIncidencias {

    ResultadoIncidencias comunicarIncidencia(DatosIncidencia datos);

    ResultadoIncidencias consultarIncidencias(String dniPaciente);
}
