package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.informe.DatosImagen;
import java.nio.file.Path;

/** Lo que el controlador necesita de cualquier vista del CdU40 (D-032). */
public interface VistaGuardarImagenLocal {

    /**
     * @return los textos tal como están escritos (sin validar). Sin fichero elegido, el nombre y el contenido
     *         son null; si el fichero no se ha podido leer, el nombre está y el contenido es null
     */
    DatosImagen obtenerDatos();

    /**
     * Pregunta al médico dónde guardar el fichero.
     *
     * @return la ruta elegida, o null si cancela
     */
    Path elegirDestino(String nombreSugerido);

    void mostrarExito(String mensaje);

    void mostrarError(String mensaje);

    void limpiar();
}
