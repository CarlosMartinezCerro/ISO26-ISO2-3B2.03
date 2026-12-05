package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.cita.DatosCancelacionCitaPaciente;

/** CdU4 · Cancelar cita: lo que el controlador necesita de la vista (MVC, D-007). */
public interface VistaCancelarCitaPaciente {

    /** @return los datos escritos (sin espacios en los extremos), o null si falta alguno */
    DatosCancelacionCitaPaciente obtenerDatos();

    /** @return true si el paciente confirma que quiere cancelar la cita */
    boolean confirmarCancelacion(String idCita);

    void mostrarExito(String mensaje);

    void mostrarError(String mensaje);

    void limpiar();
}
