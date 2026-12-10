package es.uclm.esi.iso2.radiodiagnostico.vista;

import java.time.LocalDate;

/** CdU32 · Generar informes operativos: lo que el controlador necesita de la vista (MVC, D-007). */
public interface VistaInformesOperativos {

    /** @return la fecha desde, o null si está vacía o no es una fecha dd/mm/aaaa */
    LocalDate obtenerDesde();

    /** @return la fecha hasta, o null si está vacía o no es una fecha dd/mm/aaaa */
    LocalDate obtenerHasta();

    /** Muestra el texto del informe y el mensaje del servidor. */
    void mostrarInforme(String texto, String mensaje);

    /** Borra el informe que se estuviera mostrando. */
    void limpiar();

    void mostrarError(String mensaje);
}
