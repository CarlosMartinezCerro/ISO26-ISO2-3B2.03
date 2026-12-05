package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.notificacion.PeticionNotificacionInforme;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.ResultadoNotificacion;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import java.util.Objects;

/** API REST del CdU7: {@code POST /informes/{idInforme}/notificaciones} con {@code {"canal": "SMS"}}. */
public class RutasNotificacionInforme implements Rutas {

    public static final String RUTA = "/informes/{idInforme}/notificaciones";
    static final String INFORME_NO_VALIDO = "El número de informe no es válido.";
    static final String PETICION_MAL_FORMADA = "La petición de notificación no tiene un formato válido.";

    private final ControladorNotificacionInforme controlador;

    public RutasNotificacionInforme(ControladorNotificacionInforme controlador) {
        this.controlador = Objects.requireNonNull(controlador, "El controlador es obligatorio");
    }

    @Override
    public void registrar(Javalin app) {
        app.post(RUTA, this::notificar);
    }

    private void notificar(Context ctx) {
        long id;
        try {
            id = Long.parseLong(ctx.pathParam("idInforme"));
        } catch (NumberFormatException e) {
            ctx.status(HttpStatus.BAD_REQUEST).json(new ResultadoNotificacion(false, INFORME_NO_VALIDO, null));
            return;
        }
        PeticionNotificacionInforme peticion;
        try {
            peticion = ctx.bodyAsClass(PeticionNotificacionInforme.class);
        } catch (Exception e) {
            ctx.status(HttpStatus.BAD_REQUEST).json(new ResultadoNotificacion(false, PETICION_MAL_FORMADA, null));
            return;
        }
        ResultadoNotificacion resultado =
                controlador.notificarInforme(id, peticion == null ? null : peticion.canal());
        ctx.status(resultado.correcto() ? HttpStatus.CREATED : HttpStatus.BAD_REQUEST).json(resultado);
    }
}
