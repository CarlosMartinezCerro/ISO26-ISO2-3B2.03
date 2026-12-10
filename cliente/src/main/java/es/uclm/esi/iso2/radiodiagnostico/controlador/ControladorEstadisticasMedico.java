package es.uclm.esi.iso2.radiodiagnostico.controlador;

/** Controlador del cliente para el CdU21 · Consultar estadísticas de mis solicitudes. */
public interface ControladorEstadisticasMedico {

    /** Lee el médico y el periodo de la vista, pide las estadísticas y las muestra. */
    void consultar();
}
