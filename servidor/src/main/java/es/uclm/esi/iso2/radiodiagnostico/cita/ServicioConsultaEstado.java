package es.uclm.esi.iso2.radiodiagnostico.cita;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.EstadoSolicitud;
import java.time.LocalDate;
import java.util.List;

/** Contrato del servidor para el CdU14 · Consultar estado de solicitudes y agenda (RF-10). Lo usa el médico. */
public interface ServicioConsultaEstado {

    /**
     * Solicitudes que ha pedido el médico, con su estado, ordenadas por fecha prevista.
     * Solicitudes diagnósticas (CdU12) y repeticiones de seguimiento (CdU13), filtradas por propietario.
     *
     * @param estado solo las que estén en ese estado, o todas si es null
     * @throws DatosConsultaInvalidosException si falta el DNI del médico
     * @throws es.uclm.esi.iso2.radiodiagnostico.prueba.UsuarioNoMedicoException si el DNI no es de un médico
     */
    List<SolicitudMedico> consultarSolicitudes(String dniMedico, EstadoSolicitud estado);

    /**
     * Agenda de realización: citas ASIGNADA o CONFIRMADA entre las dos fechas, ambas incluidas,
     * ordenadas por fecha y hora.
     *
     * @throws DatosConsultaInvalidosException si falta alguna fecha o {@code hasta} es anterior a {@code desde}
     */
    List<Cita> consultarAgenda(LocalDate desde, LocalDate hasta);

    /** Agenda del médico autenticado. Implementaciones deben filtrar por solicitudes de su propiedad. */
    default List<Cita> consultarAgenda(String dniMedico, LocalDate desde, LocalDate hasta) {
        throw new UnsupportedOperationException("La agenda debe filtrarse por el médico autenticado.");
    }
}
