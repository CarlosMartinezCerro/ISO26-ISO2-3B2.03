package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.autenticacion.GestorSesiones;
import es.uclm.esi.iso2.radiodiagnostico.autenticacion.ProveedorIdentidadSesion;
import es.uclm.esi.iso2.radiodiagnostico.autenticacion.ServicioAutenticacion;
import es.uclm.esi.iso2.radiodiagnostico.controlador.Rutas;
import es.uclm.esi.iso2.radiodiagnostico.rol.Permiso;
import es.uclm.esi.iso2.radiodiagnostico.rol.ServicioRoles;
import io.javalin.Javalin;
import io.javalin.http.Context;
import java.util.*;
import java.net.URI;

/** Endpoints de sesión y control central de autenticación/permisos para la API de producción. */
public final class RutasAutenticacion implements Rutas {
    public static final String LOGIN = "/auth/login", ACTUAL = "/auth/sesion", LOGOUT = "/auth/logout";
    private final ControladorAutenticacion controlador;
    private final GestorSesiones sesiones;
    private final ServicioRoles roles;
    private final ProveedorIdentidadSesion proveedor;
    public RutasAutenticacion(ServicioAutenticacion servicio, GestorSesiones sesiones, ServicioRoles roles) {
        this.controlador = new ControladorAutenticacion(servicio, sesiones, roles);
        this.sesiones = sesiones; this.roles = roles; this.proveedor = new ProveedorIdentidadSesion(sesiones);
    }
    public ProveedorIdentidadSesion proveedor() { return proveedor; }
    @Override public void registrar(Javalin app) {
        app.before(ctx -> autorizar(ctx));
        app.post(LOGIN, controlador::iniciar); app.get(ACTUAL, controlador::actual); app.post(LOGOUT, controlador::cerrar);
    }
    private void autorizar(Context ctx) {
        String path = ctx.path();
        if (modifica(ctx.method().name()) && !origenPermitido(ctx)) {
            ctx.status(403).json(Map.of("error", "Origen no permitido.")); ctx.skipRemainingHandlers(); return;
        }
        if (LOGIN.equals(path) || "/pruebas-disponibles".equals(path)) return;
        var identidad = proveedor.obtenerIdentidad(ctx);
        if (identidad.isEmpty()) { ctx.status(401).json(Map.of("error", "Se requiere iniciar sesión.")); ctx.skipRemainingHandlers(); return; }
        ctx.attribute("identidadAutenticada", identidad.get());
        if (ACTUAL.equals(path) || LOGOUT.equals(path)) return;
        Permiso permiso = permiso(path, ctx.method().name(), identidad.get().rol());
        if (permiso != null && !roles.tienePermiso(identidad.get().rol(), permiso)) {
            ctx.status(403).json(Map.of("error", "El usuario no tiene permiso para esta operación.")); ctx.skipRemainingHandlers(); return;
        }
        if (permiso == null) {
            ctx.status(403).json(Map.of("error", "La operación no está habilitada para esta identidad.")); ctx.skipRemainingHandlers(); return;
        }
        // Las rutas /medicos/{dni}/... siempre se limitan al médico de la sesión.
        String[] partes = path.split("/");
        if (partes.length > 2 && "pacientes".equals(partes[1])
                && identidad.get().rol() == es.uclm.esi.iso2.radiodiagnostico.rol.Rol.PACIENTE
                && !Objects.equals(partes[2], identidad.get().dniFuncional())) {
            ctx.status(403).json(Map.of("error", "No puede acceder a recursos de otro paciente.")); ctx.skipRemainingHandlers(); return;
        }
        if (partes.length > 2 && "medicos".equals(partes[1]) &&
                !Objects.equals(partes[2], identidad.get().dniFuncional())) {
            ctx.status(403).json(Map.of("error", "No puede acceder a recursos de otro médico.")); ctx.skipRemainingHandlers(); return;
        }
    }
    private static boolean modifica(String metodo) {
        return Set.of("POST", "PUT", "PATCH", "DELETE").contains(metodo);
    }
    /** Rechaza peticiones de navegador con Origin/Referer ajeno; clientes nativos pueden omitirlos. */
    private static boolean origenPermitido(Context ctx) {
        String origen = ctx.req().getHeader("Origin");
        if (origen == null || origen.isBlank()) origen = ctx.req().getHeader("Referer");
        if (origen == null || origen.isBlank()) return true;
        try {
            URI enviado = URI.create(origen);
            String esquemaActual = ctx.req().getScheme();
            String hostActual = ctx.req().getServerName();
            int puertoActual = ctx.req().getServerPort();
            int puertoEnviado = enviado.getPort() >= 0 ? enviado.getPort()
                    : "https".equalsIgnoreCase(enviado.getScheme()) ? 443 : 80;
            int puertoNormalizado = puertoActual >= 0 ? puertoActual
                    : "https".equalsIgnoreCase(esquemaActual) ? 443 : 80;
            return enviado.getHost() != null && enviado.getHost().equalsIgnoreCase(hostActual)
                    && enviado.getScheme() != null && enviado.getScheme().equalsIgnoreCase(esquemaActual)
                    && puertoEnviado == puertoNormalizado;
        } catch (RuntimeException e) { return false; }
    }
    private static Permiso permiso(String path, String method, es.uclm.esi.iso2.radiodiagnostico.rol.Rol rol) {
        if ("/informes-operativos".equals(path)) return Permiso.GENERAR_INFORMES_OPERATIVOS;
        if ("/admisiones".equals(path)) return Permiso.GESTIONAR_PACIENTES;
        if ("/agenda".equals(path)) return Permiso.GESTIONAR_SOLICITUDES;
        if (path.matches("^/medicos/[^/]+/agenda/[^/]+(?:/huecos(?:/[^/]+/bloqueo)?)?$")
                || path.equals("/solicitudes/prioridad") || path.equals("/solicitudes/resumenes")
                || path.equals("/solicitudes/prioridades") || path.matches("^/solicitudes/[^/]+/prioridad$"))
            return Permiso.GESTIONAR_AGENDAS;
        if (path.matches("^/medicos/[^/]+/solicitudes$") ) return Permiso.GESTIONAR_SOLICITUDES;
        if (path.matches("^/medicos/[^/]+/estadisticas$")) return Permiso.CONSULTAR_ESTADISTICAS;
        if ("/parametros".equals(path) || path.startsWith("/parametros/")) return Permiso.CONFIGURAR_PARAMETROS;
        if ("/roles".equals(path) || path.startsWith("/roles/")) return Permiso.GESTIONAR_ROLES_Y_PERMISOS;
        if (path.startsWith("/auditoria")) return Permiso.AUDITAR_ACCESOS;
        if (path.startsWith("/pacientes/") && path.contains("/notificaciones")) return Permiso.RECIBIR_NOTIFICACIONES;
        if (path.startsWith("/pacientes/") && path.contains("/incidencias")) return Permiso.GESTIONAR_CITAS_PROPIAS;
        if (path.startsWith("/pacientes/") && path.endsWith("/imagenes")) return Permiso.CONSULTAR_HISTORIAL;
        if (path.startsWith("/pacientes/") && "GET".equals(method)) return rol == es.uclm.esi.iso2.radiodiagnostico.rol.Rol.PACIENTE
                ? Permiso.CONSULTAR_HISTORIAL : Permiso.GESTIONAR_PACIENTES;
        if (path.startsWith("/pacientes")) return Permiso.GESTIONAR_PACIENTES;
        if (path.startsWith("/medicos/") && path.contains("/seguimientos/")) return Permiso.GESTIONAR_SOLICITUDES;
        if (path.equals("/solicitudes") && "POST".equals(method)) return Permiso.SOLICITAR_PRUEBAS;
        if (path.equals("/pruebas-disponibles")) return null;
        if (path.equals("/seguimientos")) return "GET".equals(method) ? Permiso.CONSULTAR_HISTORIAL : Permiso.SOLICITAR_PRUEBAS;
        if (path.startsWith("/informes/antecedentes") || path.startsWith("/informes/") && "GET".equals(method)
                || "/informes".equals(path) && "GET".equals(method)) return Permiso.CONSULTAR_INFORMES_E_IMAGENES;
        if (path.startsWith("/informes") || path.startsWith("/imagenes") && "POST".equals(method)) return Permiso.CREAR_INFORMES_E_IMAGENES;
        if (path.startsWith("/imagenes") || path.endsWith("/imagenes")) return Permiso.CONSULTAR_INFORMES_E_IMAGENES;
        if (path.contains("/incidencias")) return Permiso.GESTIONAR_CITAS_PROPIAS;
        if (path.startsWith("/notificaciones")) return "GET".equals(method) ? Permiso.RECIBIR_NOTIFICACIONES : Permiso.GESTIONAR_PACIENTES;
        if (path.startsWith("/citas/") && (path.endsWith("/confirmacion") || path.endsWith("/cambios")
                || path.endsWith("/cancelacion-paciente") || path.endsWith("/encuesta"))) return Permiso.GESTIONAR_CITAS_PROPIAS;
        if (path.startsWith("/citas/") && path.endsWith("/realizacion")) return Permiso.REGISTRAR_REALIZACION;
        if ("GET".equals(method) && path.matches("^/citas/[^/]+$")) return Permiso.REGISTRAR_REALIZACION;
        if (path.startsWith("/citas/") && (path.endsWith("/cancelacion") || path.endsWith("/reprogramacion"))
                || path.equals("/citas/busqueda")) return Permiso.GESTIONAR_CITAS;
        if (path.equals("/solicitudes/pendientes")) return Permiso.GESTIONAR_CITAS;
        if (path.equals("/citas")) return "GET".equals(method)
                ? (rol == es.uclm.esi.iso2.radiodiagnostico.rol.Rol.PACIENTE ? Permiso.CONSULTAR_CITAS : Permiso.GESTIONAR_CITAS)
                : Permiso.GESTIONAR_CITAS;
        if (path.startsWith("/historial")) return Permiso.CONSULTAR_HISTORIAL;
        if (path.startsWith("/estadisticas")) return Permiso.CONSULTAR_ESTADISTICAS;
        return null;
    }
}
