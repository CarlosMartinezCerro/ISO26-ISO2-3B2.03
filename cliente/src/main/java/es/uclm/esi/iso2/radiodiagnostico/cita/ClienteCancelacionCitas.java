package es.uclm.esi.iso2.radiodiagnostico.cita;

/** Comunicación del cliente con el servidor para el CdU27. */
public interface ClienteCancelacionCitas {

    /** @throws ErrorComunicacionException si no se puede contactar con el servidor */
    ResultadoCancelacion cancelarCita(DatosCancelacionCita datos);
}
