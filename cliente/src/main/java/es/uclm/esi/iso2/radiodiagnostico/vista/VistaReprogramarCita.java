package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosReprogramacionCita;
import java.util.List;

/** Lo que el controlador necesita de cualquier vista del CdU26 (escritorio, web...). */
public interface VistaReprogramarCita {

    /** @return el código de cita o el DNI escrito para buscar */
    String obtenerTextoBusqueda();

    void mostrarCitas(List<CitaPaciente> citas);

    /** @return los datos introducidos, o null si están incompletos o mal escritos */
    DatosReprogramacionCita obtenerDatos();

    void mostrarExito(String mensaje);

    /** Muestra una reprogramación completada cuyo aviso tuvo un resultado parcial. */
    void mostrarAviso(String mensaje);

    void mostrarError(String mensaje);
}
