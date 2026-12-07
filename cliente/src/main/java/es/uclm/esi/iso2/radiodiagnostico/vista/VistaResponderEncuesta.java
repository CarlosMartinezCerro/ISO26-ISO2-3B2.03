package es.uclm.esi.iso2.radiodiagnostico.vista;

/** Vista del CdU9 · Responder encuesta de satisfacción, tal como la ve el controlador. */
public interface VistaResponderEncuesta {

    /** @return el código de la cita escrito, recortado ({@code ""} si no hay nada) */
    String obtenerIdCita();

    /** @return el DNI escrito, recortado ({@code ""} si no hay nada) */
    String obtenerDniPaciente();

    /** @return la valoración elegida (1 a 5) o {@code null} si la pregunta está sin responder */
    Integer obtenerAtencion();

    Integer obtenerPuntualidad();

    Integer obtenerInstalaciones();

    Integer obtenerInformacion();

    /** @return el comentario tal cual (puede estar vacío) */
    String obtenerComentario();

    void mostrarExito(String mensaje);

    void mostrarError(String mensaje);

    /** Deja el formulario como recién abierto, salvo el DNI. */
    void limpiar();
}
