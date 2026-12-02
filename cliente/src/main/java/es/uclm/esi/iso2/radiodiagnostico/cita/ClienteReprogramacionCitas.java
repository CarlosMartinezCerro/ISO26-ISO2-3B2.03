package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.util.List;

/** Comunicación del cliente con el servidor para el CdU26. */
public interface ClienteReprogramacionCitas {

    /**
     * Busca citas por el código de la cita o por el DNI del paciente.
     *
     * @throws ErrorComunicacionException si no se puede contactar con el servidor
     */
    List<CitaPaciente> buscarCitas(String idCitaODni);

    /** @throws ErrorComunicacionException si no se puede contactar con el servidor */
    ResultadoReprogramacion reprogramarCita(DatosReprogramacionCita datos);
}
