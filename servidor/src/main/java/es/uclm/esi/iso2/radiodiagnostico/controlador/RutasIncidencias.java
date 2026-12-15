package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.incidencia.DatosIncidencia;
import es.uclm.esi.iso2.radiodiagnostico.incidencia.ResultadoIncidencias;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import java.util.Objects;

/**
 * API REST del CdU8 (D-009, D-023).
 *
 * <pre>
 * POST /pacientes/{dniPaciente}/incidencias   cuerpo {"tipo","descripcion","idCita"} (idCita opcional)
 * GET  /pacientes/{dniPaciente}/incidencias   incidencias del paciente, de la más reciente a la más antigua
 *   respuesta: {"correcto","mensaje","incidencias"} con 200, 400, 404 o 500
 * </pre>
 */
public class RutasIncidencias implements Rutas {

    public static final String RUTA_INCIDENCIAS = "/pacientes/{dniPaciente}/incidencias";
    static final String PETICION_MAL_FORMADA = "La petición de incidencia no tiene un formato válido.";

    private final ControladorIncidencias controlador;

    public RutasIncidencias(ControladorIncidencias controlador) {
        this.controlador = Objects.requireNonNull(controlador, "El controlador es obligatorio");
    }

    @Override
    public void registrar(Javalin app) {
        app.post(RUTA_INCIDENCIAS, this::comunicarIncidencia);
        app.get(RUTA_INCIDENCIAS, ctx -> responder(ctx,
                controlador.consultarIncidencias(ctx.pathParam("dniPaciente"))));
    }

    private void comunicarIncidencia(Context ctx) {
        DatosIncidencia datos;
        try {
            datos = ctx.bodyAsClass(DatosIncidencia.class);
        } catch (Exception e) {
            // Jackson lanza excepciones comprobadas que Javalin no declara, por eso se captura Exception.
            ctx.status(HttpStatus.BAD_REQUEST).json(ResultadoIncidencias.error(PETICION_MAL_FORMADA));
            return;
        }
        responder(ctx, controlador.comunicarIncidencia(ctx.pathParam("dniPaciente"), datos));
    }

    private static void responder(Context ctx, ControladorIncidencias.Respuesta respuesta) {
        ctx.status(respuesta.codigo()).json(respuesta.resultado());
    }
}
