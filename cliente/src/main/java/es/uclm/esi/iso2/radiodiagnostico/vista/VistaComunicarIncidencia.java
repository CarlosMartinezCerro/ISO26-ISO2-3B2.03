package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.incidencia.DatosIncidencia;
import es.uclm.esi.iso2.radiodiagnostico.incidencia.Incidencia;
import java.util.List;

/** Lo que el controlador necesita de cualquier vista del CdU8. */
public interface VistaComunicarIncidencia {

    /** @return el DNI escrito, sin espacios alrededor (puede ser vacío) */
    String obtenerDni();

    /** @return los datos de la incidencia, o null si falta el DNI, el tipo o la descripción */
    DatosIncidencia obtenerDatos();

    /** Muestra la lista de incidencias (vacía para limpiarla). */
    void mostrarIncidencias(List<Incidencia> incidencias);

    /** Vacía la descripción y el código de la cita (el DNI se mantiene). */
    void limpiarFormulario();

    void mostrarExito(String mensaje);

    void mostrarError(String mensaje);
}
