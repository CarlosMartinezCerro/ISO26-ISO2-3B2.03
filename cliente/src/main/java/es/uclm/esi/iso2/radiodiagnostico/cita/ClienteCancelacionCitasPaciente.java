package es.uclm.esi.iso2.radiodiagnostico.cita;

/** CdU4 · Cancelar cita: envía al servidor la cancelación que pide el paciente. */
public interface ClienteCancelacionCitasPaciente {

    /**
     * @return el resultado del servidor, tanto si cancela como si rechaza la cancelación
     * @throws ErrorComunicacionException si no se puede hablar con el servidor o responde algo no válido
     */
    ResultadoCancelacion cancelarCita(DatosCancelacionCitaPaciente datos);
}
