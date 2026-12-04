package es.uclm.esi.iso2.radiodiagnostico.vista;

/** Vista del CdU7 · Notificar informe, tal como la ve el controlador. */
public interface VistaNotificarInforme {

    /** @return el número de informe escrito, recortado ({@code ""} si no hay nada) */
    String obtenerIdInforme();

    /** @return {@code "SMS"}, {@code "APLICACION"} o {@code null} si no se ha elegido canal */
    String obtenerCanal();

    void mostrarExito(String mensaje);

    void mostrarError(String mensaje);

    /** Vacía el número de informe para poder avisar de otro. */
    void limpiar();
}
