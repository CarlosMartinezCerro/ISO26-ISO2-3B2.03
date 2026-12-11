package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosConsultaInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoConsultaAgenda;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoConsultaSolicitudes;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioConsultaEstado;
import es.uclm.esi.iso2.radiodiagnostico.cita.SolicitudMedico;
import es.uclm.esi.iso2.radiodiagnostico.prueba.UsuarioNoMedicoException;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.EstadoSolicitud;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Controlador del servidor para el CdU14 · Consultar estado de solicitudes y agenda.
 * Recibe las peticiones del cliente, llama al modelo y convierte sus
 * excepciones en respuestas con un mensaje que el cliente puede mostrar.
 * Los fallos de la base de datos ({@link IllegalStateException}) no se capturan aquí:
 * {@link RutasConsultaEstado} responde 500 con {@link #ERROR_SOLICITUDES} o {@link #ERROR_AGENDA},
 * como la búsqueda del CdU26.
 */
public class ControladorConsultaEstado {

    static final String ERROR_SOLICITUDES =
            "No se han podido consultar las solicitudes. Inténtelo de nuevo más tarde.";
    static final String ERROR_AGENDA =
            "No se ha podido consultar la agenda. Inténtelo de nuevo más tarde.";

    private final ServicioConsultaEstado servicio;

    public ControladorConsultaEstado(ServicioConsultaEstado servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de consulta es obligatorio");
    }

    public ResultadoConsultaSolicitudes consultarSolicitudes(String dniMedico, EstadoSolicitud estado) {
        try {
            List<SolicitudMedico> solicitudes = servicio.consultarSolicitudes(dniMedico, estado);
            String mensaje = solicitudes.isEmpty()
                    ? "No hay solicitudes."
                    : solicitudes.size() == 1
                            ? "Se ha encontrado 1 solicitud."
                            : "Se han encontrado " + solicitudes.size() + " solicitudes.";
            return new ResultadoConsultaSolicitudes(true, mensaje, solicitudes);
        } catch (DatosConsultaInvalidosException | UsuarioNoMedicoException e) {
            return ResultadoConsultaSolicitudes.error(e.getMessage());
        }
    }

    public ResultadoConsultaAgenda consultarAgenda(LocalDate desde, LocalDate hasta) {
        try {
            List<Cita> citas = servicio.consultarAgenda(desde, hasta);
            String mensaje = citas.isEmpty()
                    ? "No hay citas entre esas fechas."
                    : citas.size() == 1
                            ? "Se ha encontrado 1 cita."
                            : "Se han encontrado " + citas.size() + " citas.";
            return new ResultadoConsultaAgenda(true, mensaje, citas);
        } catch (DatosConsultaInvalidosException e) {
            return ResultadoConsultaAgenda.error(e.getMessage());
        }
    }

    public ResultadoConsultaAgenda consultarAgenda(String dniMedico, LocalDate desde, LocalDate hasta) {
        try {
            List<Cita> citas = servicio.consultarAgenda(dniMedico, desde, hasta);
            String mensaje = citas.isEmpty() ? "No hay citas entre esas fechas." : "Se han encontrado " + citas.size() + " citas.";
            return new ResultadoConsultaAgenda(true, mensaje, citas);
        } catch (DatosConsultaInvalidosException | UsuarioNoMedicoException e) {
            return ResultadoConsultaAgenda.error(e.getMessage());
        }
    }
}
