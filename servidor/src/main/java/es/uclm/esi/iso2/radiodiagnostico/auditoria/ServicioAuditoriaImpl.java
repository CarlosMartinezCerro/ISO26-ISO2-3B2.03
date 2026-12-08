package es.uclm.esi.iso2.radiodiagnostico.auditoria;

import es.uclm.esi.iso2.radiodiagnostico.rol.Permiso;
import es.uclm.esi.iso2.radiodiagnostico.rol.Rol;
import es.uclm.esi.iso2.radiodiagnostico.rol.ServicioRoles;
import java.util.List;
import java.util.Objects;

/** Servicio de auditoría; delega permisos en el sistema de roles del CdU34. */
public class ServicioAuditoriaImpl implements ServicioAuditoria {
    private final AuditoriaRepositorio repositorio;
    private final ServicioRoles roles;

    public ServicioAuditoriaImpl(AuditoriaRepositorio repositorio, ServicioRoles roles) {
        this.repositorio = Objects.requireNonNull(repositorio, "El repositorio de auditoría es obligatorio");
        this.roles = Objects.requireNonNull(roles, "El servicio de roles es obligatorio");
    }

    @Override
    public void registrar(EventoAuditoria evento) {
        repositorio.guardar(Objects.requireNonNull(evento, "El evento es obligatorio"));
    }

    @Override
    public PaginaAuditoria consultar(FiltrosAuditoria filtros, ActorAuditoria actor) {
        Objects.requireNonNull(filtros, "Los filtros son obligatorios");
        if (actor == null) {
            throw new IdentidadAuditoriaNoDisponibleException();
        }
        Rol rol = Rol.desdeCodigo(actor.rol()).orElseThrow(IdentidadAuditoriaNoDisponibleException::new);
        if (!roles.tienePermiso(rol, Permiso.AUDITAR_ACCESOS)) {
            throw new AccesoAuditoriaDenegadoException();
        }
        List<EventoAuditoria> eventos = repositorio.buscar(filtros);
        return new PaginaAuditoria(eventos, repositorio.contar(filtros), filtros.pagina(), filtros.tamanoPagina());
    }
}
