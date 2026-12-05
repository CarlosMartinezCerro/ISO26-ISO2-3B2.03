package es.uclm.esi.iso2.radiodiagnostico.paciente;

/** CdU23 · Modificar paciente: consulta y modificación de un paciente en el servidor. */
public interface ClienteModificacionPacientes {

    /**
     * @return la respuesta del servidor, tanto si encuentra al paciente como si no
     * @throws ErrorComunicacionException si no se puede hablar con el servidor o responde algo no válido
     */
    ResultadoPaciente consultar(String dni);

    /**
     * @return la respuesta del servidor, tanto si modifica al paciente como si lo rechaza
     * @throws ErrorComunicacionException si no se puede hablar con el servidor o responde algo no válido
     */
    ResultadoPaciente modificar(String dni, DatosModificacionPaciente datos);
}
