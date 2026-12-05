package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.paciente.DatosPaciente;

/** Interfaz de la vista del caso de uso de baja de paciente. */
public interface VistaBajaPaciente {

    /** @return el DNI escrito (sin espacios en los extremos), o null si está vacío */
    String obtenerDni();

    /** Rellena los campos de detalle y habilita «Dar de baja». */
    void mostrarPaciente(DatosPaciente paciente);

    /** Vacía los campos de detalle y deshabilita «Dar de baja». */
    void limpiarPaciente();

    /** Limpia también el DNI de búsqueda; se usa tras una baja correcta. */
    void limpiar();

    boolean confirmarBaja(DatosPaciente paciente);

    void establecerEnviando(boolean enviando);

    void mostrarExito(String mensaje);

    void mostrarError(String mensaje);
}
