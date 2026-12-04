package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.cita.DatosAgendaMedico;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoAgendaMedico;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import java.util.Objects;

/**
 * API REST del CdU28 (D-009, D-021).
 *
 * <pre>
 * GET    /medicos/{dniMedico}/agenda/{fecha}   consulta la agenda del día y sus citas
 * PUT    /medicos/{dniMedico}/agenda/{fecha}   crea o modifica la agenda; cuerpo {"horaInicio","horaFin","sala"}
 * DELETE /medicos/{dniMedico}/agenda/{fecha}   cierra la agenda del día
 *   fecha: aaaa-mm-dd · horas: HH:mm
 *   respuesta: {"correcto","mensaje","agenda","citas"} con 200, 400, 403, 404, 409 o 500
 * </pre>
 */
public class RutasAgendaMedico implements Rutas {

    public static final String RUTA_AGENDA = "/medicos/{dniMedico}/agenda/{fecha}";
    static final String PETICION_MAL_FORMADA = "La petición de agenda no tiene un formato válido.";

    private final ControladorAgendaMedico controlador;

    public RutasAgendaMedico(ControladorAgendaMedico controlador) {
        this.controlador = Objects.requireNonNull(controlador, "El controlador es obligatorio");
    }

    @Override
    public void registrar(Javalin app) {
        app.get(RUTA_AGENDA, ctx -> responder(ctx,
                controlador.consultarAgenda(ctx.pathParam("dniMedico"), ctx.pathParam("fecha"))));
        app.put(RUTA_AGENDA, this::definirAgenda);
        app.delete(RUTA_AGENDA, ctx -> responder(ctx,
                controlador.cerrarAgenda(ctx.pathParam("dniMedico"), ctx.pathParam("fecha"))));
    }

    private void definirAgenda(Context ctx) {
        DatosAgendaMedico datos;
        try {
            datos = ctx.bodyAsClass(DatosAgendaMedico.class);
        } catch (Exception e) {
            // Jackson lanza excepciones comprobadas que Javalin no declara, por eso se captura Exception.
            ctx.status(HttpStatus.BAD_REQUEST).json(ResultadoAgendaMedico.error(PETICION_MAL_FORMADA));
            return;
        }
        responder(ctx, controlador.definirAgenda(ctx.pathParam("dniMedico"), ctx.pathParam("fecha"), datos));
    }

    private static void responder(Context ctx, ControladorAgendaMedico.Respuesta respuesta) {
        ctx.status(respuesta.codigo()).json(respuesta.resultado());
    }
}
