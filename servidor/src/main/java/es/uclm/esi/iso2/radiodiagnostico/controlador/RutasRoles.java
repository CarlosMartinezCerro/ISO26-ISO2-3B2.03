package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.rol.DatosPermisosRol;
import es.uclm.esi.iso2.radiodiagnostico.rol.ResultadoRoles;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import java.util.Objects;

/**
 * API REST del CdU34 (D-009, D-022).
 *
 * <pre>
 * GET    /roles                  todos los roles con sus permisos y el catálogo de permisos
 * PUT    /roles/{rol}/permisos   sustituye los permisos del rol; cuerpo {"permisos": ["CONSULTAR_CITAS", ...]}
 * DELETE /roles/{rol}/permisos   devuelve el rol a sus permisos por defecto
 *   respuesta: {"correcto","mensaje","roles","permisos"} con 200, 400, 404, 409 o 500
 * </pre>
 */
public class RutasRoles implements Rutas {

    public static final String RUTA_ROLES = "/roles";
    public static final String RUTA_PERMISOS_ROL = "/roles/{rol}/permisos";
    static final String PETICION_MAL_FORMADA = "La petición de permisos no tiene un formato válido.";

    private final ControladorRoles controlador;

    public RutasRoles(ControladorRoles controlador) {
        this.controlador = Objects.requireNonNull(controlador, "El controlador es obligatorio");
    }

    @Override
    public void registrar(Javalin app) {
        app.get(RUTA_ROLES, ctx -> responder(ctx, controlador.consultar()));
        app.put(RUTA_PERMISOS_ROL, this::configurar);
        app.delete(RUTA_PERMISOS_ROL, ctx -> responder(ctx, controlador.restablecer(ctx.pathParam("rol"))));
    }

    private void configurar(Context ctx) {
        DatosPermisosRol datos;
        try {
            datos = ctx.bodyAsClass(DatosPermisosRol.class);
        } catch (Exception e) {
            // Jackson lanza excepciones comprobadas que Javalin no declara, por eso se captura Exception.
            ctx.status(HttpStatus.BAD_REQUEST).json(ResultadoRoles.error(PETICION_MAL_FORMADA));
            return;
        }
        responder(ctx, controlador.configurar(ctx.pathParam("rol"), datos));
    }

    private static void responder(Context ctx, ControladorRoles.Respuesta respuesta) {
        ctx.status(respuesta.codigo()).json(respuesta.resultado());
    }
}
