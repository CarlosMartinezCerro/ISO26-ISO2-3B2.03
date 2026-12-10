package es.uclm.esi.iso2.radiodiagnostico.informe;

import java.nio.file.Path;

/**
 * CdU39 (D-028): guarda un informe en un fichero del equipo del médico, sin pasar por el
 * servidor. Ocupa el lugar que en otros casos de uso tiene el cliente HTTP.
 */
public interface AlmacenInformesLocal {

    /**
     * Guarda el informe en {@code destino}. Si ya existe un fichero con ese nombre se
     * reemplaza (la confirmación la pide el diálogo del sistema, SU-6).
     *
     * @return la ruta absoluta del fichero escrito, que puede diferir de {@code destino}
     *         porque se le añade la extensión {@code .json} si falta
     * @throws ErrorGuardadoLocalException si no se ha podido escribir; el fichero que
     *         hubiera antes en esa ruta queda intacto
     */
    Path guardar(DatosCreacionInforme datos, Path destino);
}
