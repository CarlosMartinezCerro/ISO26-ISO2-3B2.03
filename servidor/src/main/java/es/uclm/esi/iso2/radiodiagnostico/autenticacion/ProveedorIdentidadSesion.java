package es.uclm.esi.iso2.radiodiagnostico.autenticacion;

import es.uclm.esi.iso2.radiodiagnostico.auditoria.ActorAuditoria;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.ProveedorIdentidadAuditoria;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorAutenticacion;
import io.javalin.http.Context;
import java.util.Optional;

public final class ProveedorIdentidadSesion implements ProveedorIdentidadAuditoria {
    private final GestorSesiones sesiones;
    public ProveedorIdentidadSesion(GestorSesiones sesiones) { this.sesiones = sesiones; }
    public Optional<IdentidadAutenticada> obtenerIdentidad(Context ctx) { return sesiones.obtener(ControladorAutenticacion.token(ctx)); }
    @Override public Optional<ActorAuditoria> obtener(Context ctx) {
        return obtenerIdentidad(ctx).map(i -> new ActorAuditoria(i.dniFuncional(), i.rol().name()));
    }
}
