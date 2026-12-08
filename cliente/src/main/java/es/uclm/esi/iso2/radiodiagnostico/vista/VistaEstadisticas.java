package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.estadisticas.Estadisticas;

public interface VistaEstadisticas {

    void mostrarEstadisticas(Estadisticas estadisticas);

    void mostrarCargando(boolean cargando);

    void mostrarError(String mensaje);
}
