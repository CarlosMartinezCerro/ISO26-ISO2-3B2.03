package es.uclm.esi.iso2.radiodiagnostico.vista;

import java.nio.file.Path;

import es.uclm.esi.iso2.radiodiagnostico.informe.DatosCreacionInforme;

/** Lo que el controlador necesita de cualquier vista del CdU39 (D-0XX). */
public interface VistaGuardarInformeLocal {

    /**
     * @return los textos tal como están escritos (sin validar) y la fecha, que es null si
     *         el campo está vacío o no tiene el formato dd/mm/aaaa
     */
    DatosCreacionInforme obtenerDatos();

    /** @return el texto escrito en el campo de fecha, para distinguir «vacía» de «mal escrita» */
    String obtenerTextoFecha();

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
