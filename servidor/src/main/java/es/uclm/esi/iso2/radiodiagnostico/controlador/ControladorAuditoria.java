package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.auditoria.AccesoAuditoriaDenegadoException;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.ActorAuditoria;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.ErrorAuditoriaException;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.FiltrosAuditoria;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.IdentidadAuditoriaNoDisponibleException;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.PaginaAuditoria;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.ResultadoConsultaAuditoria;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.ServicioAuditoria;
import java.util.Objects;

/** Traduce los resultados del servicio de auditoría a respuestas HTTP. */
public class ControladorAuditoria {
    public record Respuesta(int codigo, Object cuerpo) { }

    private final ServicioAuditoria servicio;

    public ControladorAuditoria(ServicioAuditoria servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de auditoría es obligatorio");
    }

    public Respuesta consultar(FiltrosAuditoria filtros, ActorAuditoria actor) {
        try {
            PaginaAuditoria pagina = servicio.consultar(filtros, actor);
            return new Respuesta(200, ResultadoConsultaAuditoria.correcto(pagina));
        } catch (IdentidadAuditoriaNoDisponibleException e) {
            return new Respuesta(401, ResultadoConsultaAuditoria.error(e.getMessage()));
        } catch (AccesoAuditoriaDenegadoException e) {
            return new Respuesta(403, ResultadoConsultaAuditoria.error(e.getMessage()));
        } catch (IllegalArgumentException e) {
            return new Respuesta(400, ResultadoConsultaAuditoria.error(e.getMessage()));
        } catch (ErrorAuditoriaException e) {
            return new Respuesta(503, ResultadoConsultaAuditoria.error(
                    "No se pudo consultar la auditoría. Inténtelo más tarde."));
        } catch (RuntimeException e) {
            return new Respuesta(500, ResultadoConsultaAuditoria.error(
                    "Se produjo un error interno al consultar la auditoría."));
        }
    }
}
