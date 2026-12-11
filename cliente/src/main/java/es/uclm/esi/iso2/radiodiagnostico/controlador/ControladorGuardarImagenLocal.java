package es.uclm.esi.iso2.radiodiagnostico.controlador;

/** CdU40 (D-032): guardar en un fichero local una imagen que no se puede enviar al servidor. */
public interface ControladorGuardarImagenLocal {

    /** Valida la imagen, pide la ruta a la vista y la guarda. */
    void guardarImagen();
}
