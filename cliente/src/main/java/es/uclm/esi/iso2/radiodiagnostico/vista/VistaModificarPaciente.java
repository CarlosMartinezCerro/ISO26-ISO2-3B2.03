package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.paciente.DatosModificacionPaciente;
import es.uclm.esi.iso2.radiodiagnostico.paciente.DatosPaciente;

/** CdU23 · Modificar paciente: lo que el controlador necesita de la vista (MVC, D-007). */
public interface VistaModificarPaciente {

    /** @return el DNI escrito (sin espacios en los extremos), o null si está vacío */
    String obtenerDni();

    /**
     * @return los datos escritos (sin espacios en los extremos), o null si falta el nombre,
     *         los apellidos o la fecha, o si la fecha no tiene el formato dd/mm/aaaa
     */
    DatosModificacionPaciente obtenerDatos();

    /** Rellena el formulario con los datos actuales del paciente. */
    void mostrarPaciente(DatosPaciente paciente);

    void mostrarExito(String mensaje);

    void mostrarError(String mensaje);

    void limpiar();
}
