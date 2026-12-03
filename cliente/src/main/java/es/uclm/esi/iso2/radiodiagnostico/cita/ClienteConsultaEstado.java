package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.time.LocalDate;

/** Comunicación del cliente con el servidor para el CdU14. */
public interface ClienteConsultaEstado {

    /**
     * Solicitudes del médico, con su estado.
     *
     * @param estado PENDIENTE, CITADA o CANCELADA; null para todas
     * @throws ErrorComunicacionException si no se puede contactar con el servidor
     */
    ResultadoConsultaSolicitudes consultarSolicitudes(String dniMedico, String estado);

    /**
     * Citas ASIGNADA o CONFIRMADA entre las dos fechas, ambas incluidas.
     *
     * @throws ErrorComunicacionException si no se puede contactar con el servidor
     */
    ResultadoConsultaAgenda consultarAgenda(LocalDate desde, LocalDate hasta);
}
