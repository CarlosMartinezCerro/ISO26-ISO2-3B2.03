package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.cita.CambioNoSolicitableException;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosCambioCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosCambioInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoCambioCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioCambioCitas;
import es.uclm.esi.iso2.radiodiagnostico.cita.SolicitudCambioCita;
import java.util.Objects;

public class ControladorCambioCitas {

    private final ServicioCambioCitas servicio;

    public ControladorCambioCitas(ServicioCambioCitas servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de cambios es obligatorio");
    }

    public ResultadoCambioCita solicitarCambio(String idCita, DatosCambioCita datos) {
        try {
            if (datos == null) {
                throw new DatosCambioInvalidosException("Los datos del cambio son obligatorios.");
            }
            SolicitudCambioCita solicitud = servicio.solicitarCambio(
                    idCita, datos.dniPaciente(), datos);
            return new ResultadoCambioCita(true,
                    "La solicitud de cambio queda pendiente de aprobación.",
                    solicitud.id());
        } catch (DatosCambioInvalidosException | CambioNoSolicitableException
                 | CitaNoEncontradaException e) {
            return new ResultadoCambioCita(false, e.getMessage(), null);
        } catch (IllegalStateException e) {
            return new ResultadoCambioCita(false,
                    "No se pudo procesar la solicitud de cambio.", null);
        }
    }
}
