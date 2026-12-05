package es.uclm.esi.iso2.radiodiagnostico.controlador;

/** CdU23 · Modificar paciente: lo que la vista pide al controlador. */
public interface ControladorModificarPaciente {

    /** Busca el paciente cuyo DNI ha escrito el usuario y muestra sus datos. */
    void buscar();

    /** Guarda los cambios del paciente que se ha buscado. */
    void guardar();
}
