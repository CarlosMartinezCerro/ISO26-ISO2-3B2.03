package es.uclm.esi.iso2.radiodiagnostico.informe;

import java.nio.file.Path;

/**
 * CdU40 (D-032): guarda una imagen médica en un fichero del equipo del médico, sin pasar por el servidor.
 * Ocupa el lugar que en el CdU17 tiene el cliente HTTP.
 */
public interface AlmacenImagenesLocal {

    /**
     * Guarda la imagen en {@code destino}. Si ya existe un fichero con ese nombre se reemplaza (la
     * confirmación la pide el diálogo del sistema).
     *
     * @return la ruta absoluta del fichero escrito, que puede diferir de {@code destino} porque se le añade
     *         la extensión {@code .json} si falta
     * @throws ErrorGuardadoImagenLocalException si no se ha podido escribir; el fichero que hubiera antes en
     *         esa ruta queda intacto
     */
    Path guardar(DatosImagen datos, Path destino);
}
