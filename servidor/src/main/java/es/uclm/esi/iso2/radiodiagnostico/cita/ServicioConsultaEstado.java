package es.uclm.esi.iso2.radiodiagnostico.cita;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.EstadoSolicitud;
import java.time.LocalDate;
import java.util.List;

/** Contrato del servidor para el CdU14 · Consultar estado de solicitudes y agenda (RF-10). Lo usa el médico. */
public interface ServicioConsultaEstado {

    /**
     * Solicitudes que ha pedido el médico, con su estado, ordenadas por fecha prevista.
     * Por ahora solo las de seguimiento (CdU13): las diagnósticas del CdU12 no guardan el médico (D-019).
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
}
