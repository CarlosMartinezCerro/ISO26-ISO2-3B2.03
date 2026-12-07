package es.uclm.esi.iso2.radiodiagnostico.controlador;

/** Operaciones de cliente del caso de uso de baja de paciente. */
public interface ControladorBajaPaciente {

    /** Busca el paciente cuyo DNI se ha escrito y muestra sus datos si existe. */
    void buscar();

    /** Da de baja al paciente buscado, previa confirmación. */
    void darDeBaja();
}
