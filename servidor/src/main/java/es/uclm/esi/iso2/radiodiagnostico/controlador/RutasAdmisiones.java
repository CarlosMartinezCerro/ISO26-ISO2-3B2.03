package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.admision.DatosAdmision;
import es.uclm.esi.iso2.radiodiagnostico.admision.ResultadoAdmision;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import java.util.Objects;

/**
 * API REST del CdU37 (D-009, D-030).
 *
 * <pre>
 * POST /admisiones                   registra la llegada del paciente a su cita; cuerpo {"idCita","dniPaciente"}
 * GET  /admisiones?fecha=aaaa-mm-dd  admisiones de las citas de ese día, por hora
 *   respuesta: {"correcto","mensaje","admision","admisiones"} con 200, 400, 404, 409, 500 o 503
 * </pre>
 */
public class RutasAdmisiones implements Rutas {

    public static final String RUTA = "/admisiones";
    static final String PETICION_MAL_FORMADA = "La petición de admisión no tiene un formato válido.";

    private final ControladorAdmisiones controlador;

    public RutasAdmisiones(ControladorAdmisiones controlador) {
        this.controlador = Objects.requireNonNull(controlador, "El controlador es obligatorio");
    }

    @Override
    public void registrar(Javalin app) {
        app.post(RUTA, this::registrarAdmision);
        app.get(RUTA, ctx -> responder(ctx, controlador.consultarAdmisiones(ctx.queryParam("fecha"))));
    }

    private void registrarAdmision(Context ctx) {
        DatosAdmision datos;
        try {
            datos = ctx.bodyAsClass(DatosAdmision.class);
        } catch (Exception e) {
            // Jackson lanza excepciones comprobadas que Javalin no declara, por eso se captura Exception.
            ctx.status(HttpStatus.BAD_REQUEST).json(ResultadoAdmision.error(PETICION_MAL_FORMADA));
            return;
        }
        responder(ctx, controlador.registrarAdmision(datos));
    }

    private static void responder(Context ctx, ControladorAdmisiones.Respuesta respuesta) {
        ctx.status(respuesta.codigo()).json(respuesta.resultado());
    }
}
