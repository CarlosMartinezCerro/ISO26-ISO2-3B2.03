package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.cita.DatosBloqueoHueco;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoHuecosAgenda;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import java.util.Objects;

/**
 * API REST del CdU31 (D-009, D-027).
 *
 * <pre>
 * GET    /medicos/{dniMedico}/agenda/{fecha}/huecos                 huecos de la agenda con su estado
 * POST   /medicos/{dniMedico}/agenda/{fecha}/huecos/{hora}/bloqueo  bloquea un hueco; cuerpo {"motivo"}
 * DELETE /medicos/{dniMedico}/agenda/{fecha}/huecos/{hora}/bloqueo  desbloquea un hueco
 *   fecha: aaaa-mm-dd · hora: HH:mm
 *   respuesta: {"correcto","mensaje","agenda","huecos"} con 200, 400, 403, 404, 409 o 500
 * </pre>
 */
public class RutasHuecosAgenda implements Rutas {

    public static final String RUTA_HUECOS = "/medicos/{dniMedico}/agenda/{fecha}/huecos";
    public static final String RUTA_BLOQUEO = RUTA_HUECOS + "/{hora}/bloqueo";
    static final String PETICION_MAL_FORMADA = "La petición de bloqueo no tiene un formato válido.";

    private final ControladorHuecosAgenda controlador;

    public RutasHuecosAgenda(ControladorHuecosAgenda controlador) {
        this.controlador = Objects.requireNonNull(controlador, "El controlador es obligatorio");
    }

    @Override
    public void registrar(Javalin app) {
        app.get(RUTA_HUECOS, ctx -> responder(ctx,
                controlador.consultarHuecos(ctx.pathParam("dniMedico"), ctx.pathParam("fecha"))));
        app.post(RUTA_BLOQUEO, this::bloquearHueco);
        app.delete(RUTA_BLOQUEO, ctx -> responder(ctx, controlador.desbloquearHueco(
                ctx.pathParam("dniMedico"), ctx.pathParam("fecha"), ctx.pathParam("hora"))));
    }

    private void bloquearHueco(Context ctx) {
        DatosBloqueoHueco datos;
        try {
            datos = ctx.bodyAsClass(DatosBloqueoHueco.class);
        } catch (Exception e) {
            // Jackson lanza excepciones comprobadas que Javalin no declara, por eso se captura Exception.
            ctx.status(HttpStatus.BAD_REQUEST).json(ResultadoHuecosAgenda.error(PETICION_MAL_FORMADA));
            return;
        }
        responder(ctx, controlador.bloquearHueco(ctx.pathParam("dniMedico"), ctx.pathParam("fecha"),
                ctx.pathParam("hora"), datos));
    }

    private static void responder(Context ctx, ControladorHuecosAgenda.Respuesta respuesta) {
        ctx.status(respuesta.codigo()).json(respuesta.resultado());
    }
}
