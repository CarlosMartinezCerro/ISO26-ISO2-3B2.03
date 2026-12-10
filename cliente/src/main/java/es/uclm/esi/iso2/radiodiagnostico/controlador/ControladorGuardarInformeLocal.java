package es.uclm.esi.iso2.radiodiagnostico.controlador;

/** CdU39 (D-0XX): guardar en un fichero local un informe que no se puede enviar al servidor. */
public interface ControladorGuardarInformeLocal {

    /** Valida el informe, pide la ruta a la vista y lo guarda. */
    void guardarInforme();
}
