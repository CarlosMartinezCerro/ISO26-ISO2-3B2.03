package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.configuracion.DatosHorario;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.DatosTipoPrueba;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.HorarioCitacion;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.TipoPrueba;
import java.util.List;

/** Lo que el controlador necesita de cualquier vista del CdU33 (escritorio, web...). */
public interface VistaConfigurarParametros {

    /** Muestra los parámetros; con un horario null deja vacíos sus campos. */
    void mostrarParametros(HorarioCitacion horario, List<TipoPrueba> tiposPrueba);

    /** @return el horario escrito, o null si falta algún campo o una hora está mal escrita */
    DatosHorario obtenerHorario();

    /** @return el nombre recortado del tipo nuevo y si admite seguimiento, o null si falta el nombre */
    DatosTipoPrueba obtenerNuevoTipo();

    /** @return el tipo seleccionado con lo que se ha marcado (disponible y seguimiento), o null si no hay ninguno */
    DatosTipoPrueba obtenerCambioTipo();

    void mostrarExito(String mensaje);

    void mostrarError(String mensaje);
}
