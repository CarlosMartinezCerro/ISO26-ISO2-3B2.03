package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaMedico;
import es.uclm.esi.iso2.radiodiagnostico.cita.Hueco;
import java.time.LocalDate;
import java.util.List;

/** Lo que el controlador necesita de cualquier vista del CdU31 (escritorio, web...). */
public interface VistaGestionarHuecos {

    /** @return el DNI escrito, sin espacios alrededor (puede ser vacío) */
    String obtenerDniMedico();

    /** @return la fecha escrita, o null si está vacía o no es una fecha dd/mm/aaaa válida */
    LocalDate obtenerFecha();

    /** @return el hueco seleccionado en la tabla, o null si no hay ninguno */
    Hueco obtenerHuecoSeleccionado();

    /** @return el motivo escrito, sin espacios alrededor (puede ser vacío) */
    String obtenerMotivo();

    /** Muestra la agenda y la tabla de huecos. */
    void mostrarHuecos(AgendaMedico agenda, List<Hueco> huecos);

    /** Quita de la pantalla la agenda y los huecos mostrados. */
    void limpiarHuecos();

    void mostrarExito(String mensaje);

    void mostrarError(String mensaje);
}
