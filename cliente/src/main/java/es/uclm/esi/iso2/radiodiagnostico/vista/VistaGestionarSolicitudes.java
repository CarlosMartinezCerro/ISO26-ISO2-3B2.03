package es.uclm.esi.iso2.radiodiagnostico.vista;

/** Operaciones de vista del CdU15 integradas en la ventana de consulta del CdU14. */
public interface VistaGestionarSolicitudes {
    boolean confirmarCancelacion(String mensaje);
    void mostrarResultado(String mensaje);
    void mostrarError(String mensaje);
    void actualizarSolicitudes();
    void establecerCancelacionEnCurso(boolean enCurso);
}
