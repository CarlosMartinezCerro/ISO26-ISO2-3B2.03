package es.uclm.esi.iso2.radiodiagnostico.controlador;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.uclm.esi.iso2.radiodiagnostico.autenticacion.GestorSesiones;
import es.uclm.esi.iso2.radiodiagnostico.autenticacion.IdentidadAutenticada;
import es.uclm.esi.iso2.radiodiagnostico.autenticacion.PerfilSesion;
import es.uclm.esi.iso2.radiodiagnostico.autenticacion.ServicioAutenticacion;
import io.javalin.http.Context;
import java.util.Objects;

public final class ControladorAutenticacion {
    public record Credenciales(@JsonProperty("identificador") String identificador,
                               @JsonProperty("contrasena") String contrasena) { }
    private final ServicioAutenticacion servicio;
    private final GestorSesiones sesiones;
    private final es.uclm.esi.iso2.radiodiagnostico.rol.ServicioRoles roles;
    public ControladorAutenticacion(ServicioAutenticacion servicio, GestorSesiones sesiones,
                                    es.uclm.esi.iso2.radiodiagnostico.rol.ServicioRoles roles) {
        this.servicio = Objects.requireNonNull(servicio); this.sesiones = Objects.requireNonNull(sesiones);
        this.roles = Objects.requireNonNull(roles);
    }
    public void iniciar(Context ctx) {
        Credenciales c;
        try { c = ctx.bodyAsClass(Credenciales.class); }
        catch (RuntimeException e) { ctx.status(400).json(java.util.Map.of("error", "Datos de acceso inválidos.")); return; }
        if (c == null || c.identificador() == null || c.contrasena() == null) {
            ctx.status(400).json(java.util.Map.of("error", "El identificador y la contraseña son obligatorios.")); return;
        }
        char[] clave = c.contrasena().toCharArray();
        try {
            var identidad = servicio.autenticar(c.identificador(), clave);
            if (identidad.isEmpty()) { ctx.status(401).json(java.util.Map.of("error", "Credenciales incorrectas.")); return; }
            String token = sesiones.crear(identidad.get());
            boolean secure = "https".equalsIgnoreCase(ctx.req().getScheme());
            ctx.header("Set-Cookie", GestorSesiones.COOKIE + "=" + token + "; Path=/; HttpOnly; SameSite=Lax; Max-Age=1800" + (secure ? "; Secure" : ""));
            ctx.status(200).json(perfil(identidad.get()));
        } finally { java.util.Arrays.fill(clave, '\0'); }
    }
    public void actual(Context ctx) {
        var identidad = sesiones.obtener(token(ctx));
        if (identidad.isEmpty()) { ctx.status(401).json(java.util.Map.of("error", "No hay una sesión activa.")); return; }
        ctx.status(200).json(perfil(identidad.get()));
    }
    private PerfilSesion perfil(IdentidadAutenticada identidad) {
        java.util.Set<es.uclm.esi.iso2.radiodiagnostico.rol.Permiso> permisos =
                java.util.EnumSet.noneOf(es.uclm.esi.iso2.radiodiagnostico.rol.Permiso.class);
        for (var permiso : es.uclm.esi.iso2.radiodiagnostico.rol.Permiso.values())
            if (roles.tienePermiso(identidad.rol(), permiso)) permisos.add(permiso);
        return new PerfilSesion(identidad.identificador(), identidad.dniFuncional(), identidad.rol(), java.util.Set.copyOf(permisos));
    }
    public void cerrar(Context ctx) {
        sesiones.invalidar(token(ctx));
        ctx.header("Set-Cookie", GestorSesiones.COOKIE + "=; Path=/; HttpOnly; SameSite=Lax; Max-Age=0" +
                ("https".equalsIgnoreCase(ctx.req().getScheme()) ? "; Secure" : ""));
        ctx.status(204);
    }
    public static String token(Context ctx) {
        return ctx.cookie(GestorSesiones.COOKIE);
    }
}
