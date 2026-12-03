package es.uclm.esi.iso2.radiodiagnostico.prueba;

import java.util.List;
import java.util.Optional;

public interface SolicitudSeguimientoRepositorio {

    Optional<SolicitudSeguimiento> buscarPorId(String id);

    List<SolicitudSeguimiento> buscarTodas();

    List<SolicitudSeguimiento> buscarPorPaciente(String dniPaciente);

    /** Solicitudes que ha pedido el médico (CdU14). */
    List<SolicitudSeguimiento> buscarPorMedico(String dniMedico);

    /** Guarda la solicitud, sustituyendo la que tenga el mismo id. */
    void guardar(SolicitudSeguimiento solicitud);
}
