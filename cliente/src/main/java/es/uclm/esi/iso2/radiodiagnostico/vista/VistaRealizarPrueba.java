package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaPaciente;

public interface VistaRealizarPrueba {
    String obtenerIdCita();

    String obtenerIncidencias();

    void mostrarCita(CitaPaciente cita);

    void mostrarExito(String mensaje);

    void mostrarError(String mensaje);

    void setEnvioEnCurso(boolean enCurso);
}
