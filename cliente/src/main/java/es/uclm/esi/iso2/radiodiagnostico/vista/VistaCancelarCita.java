package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.cita.DatosCancelacionCita;

/** Lo que el controlador necesita de cualquier vista del CdU27 (escritorio, web...). */
public interface VistaCancelarCita {

    /** @return los datos introducidos, o null si falta el código de la cita o el motivo */
    DatosCancelacionCita obtenerDatos();

    /** Pregunta al usuario si de verdad quiere cancelar la cita. */
    boolean confirmarCancelacion(String idCita);

    void mostrarExito(String mensaje);

    void mostrarError(String mensaje);

    /** Vacía el formulario tras una cancelación correcta. */
    void limpiar();
}
