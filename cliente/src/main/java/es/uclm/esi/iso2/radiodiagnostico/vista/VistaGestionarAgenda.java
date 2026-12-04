package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaMedico;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosAgendaMedico;
import java.time.LocalDate;
import java.util.List;

/** Lo que el controlador necesita de cualquier vista del CdU28 (escritorio, web...). */
public interface VistaGestionarAgenda {

    /** @return el DNI escrito, sin espacios alrededor (puede ser vacío) */
    String obtenerDniMedico();

    /** @return la fecha escrita, o null si está vacía o no es una fecha dd/mm/aaaa válida */
    LocalDate obtenerFecha();

    /** @return los datos para guardar la agenda, o null si falta alguno o la fecha no es válida */
    DatosAgendaMedico obtenerDatosAgenda();

    /** Pregunta si de verdad se quiere cerrar la agenda de ese médico ese día. */
    boolean confirmarCierre(String dniMedico, LocalDate fecha);

    /** Muestra la franja y la sala de la agenda y la tabla de citas. */
    void mostrarAgenda(AgendaMedico agenda, List<CitaPaciente> citas);

    /** Quita de la pantalla la agenda y las citas mostradas. */
    void limpiarAgenda();

    void mostrarExito(String mensaje);

    void mostrarError(String mensaje);
}
