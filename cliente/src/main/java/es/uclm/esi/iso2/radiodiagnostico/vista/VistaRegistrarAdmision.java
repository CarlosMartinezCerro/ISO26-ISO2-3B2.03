package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.admision.Admision;
import java.time.LocalDate;
import java.util.List;

/** Lo que el controlador necesita de cualquier vista del CdU37 (escritorio, web...). */
public interface VistaRegistrarAdmision {

    /** @return el código de la cita escrito, sin espacios alrededor (puede ser vacío) */
    String obtenerIdCita();

    /** @return el DNI del paciente escrito, sin espacios alrededor (puede ser vacío) */
    String obtenerDniPaciente();

    /** @return la fecha escrita para consultar, o null si está vacía o no es una fecha dd/mm/aaaa válida */
    LocalDate obtenerFecha();

    /** Muestra las admisiones de ese día en la tabla. */
    void mostrarAdmisiones(LocalDate fecha, List<Admision> admisiones);

    /** Vacía los campos de la cita y del paciente después de registrar una admisión. */
    void limpiarFormulario();

    void mostrarExito(String mensaje);

    void mostrarError(String mensaje);
}
