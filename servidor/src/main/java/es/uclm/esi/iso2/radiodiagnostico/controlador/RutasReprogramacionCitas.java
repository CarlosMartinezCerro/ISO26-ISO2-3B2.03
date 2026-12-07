package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.cita.DatosReprogramacionCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoNotificacionReprogramacion;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoReprogramacion;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import java.util.Map;
import java.util.Objects;

/**
 * API REST del CdU26 (D-009).
 *
 * <pre>
 * GET /citas/busqueda?texto=...   (código de la cita o DNI del paciente)
 *   respuesta: lista de citas con 200 (vacía si no hay ninguna)
 *
 * POST /citas/{idCita}/reprogramacion
 *   cuerpo:    {"nuevaFechaHora": "aaaa-mm-ddThh:mm", "motivo", "canal": "SMS|APLICACION"}
 *   respuesta: {"correcto", "mensaje", "estadoNotificacion"}; 200 si la cita se reprogramó,
 *              incluso si el aviso no pudo enviarse o confirmarse; 400 si la cita se rechazó
 * </pre>
 */
public class RutasReprogramacionCitas implements Rutas {

    public static final String RUTA_BUSQUEDA = "/citas/busqueda";
    public static final String RUTA_REPROGRAMACION = "/citas/{idCita}/reprogramacion";
    static final String PETICION_MAL_FORMADA = "La petición de reprogramación no tiene un formato válido.";

    private final ControladorReprogramacionCitas controlador;

    public RutasReprogramacionCitas(ControladorReprogramacionCitas controlador) {
        this.controlador = Objects.requireNonNull(controlador, "El controlador es obligatorio");
    }

    @Override
    public void registrar(Javalin app) {
        // TODO(permisos): cuando exista el inicio de sesión, permitir estas rutas
        // solo al personal administrativo.
        app.get(RUTA_BUSQUEDA, this::buscarCitas);
        app.post(RUTA_REPROGRAMACION, this::reprogramarCita);
    }

    private void buscarCitas(Context ctx) {
        try {
            ctx.json(controlador.buscarCitas(ctx.queryParam("texto")));
        } catch (IllegalStateException e) {
            ctx.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .json(Map.of("error", "No se pudieron consultar las citas."));
        }
    }

    private void reprogramarCita(Context ctx) {
        DatosReprogramacionCita datos;
        try {
            datos = ctx.bodyAsClass(DatosReprogramacionCita.class);
        } catch (Exception e) {
            // Jackson lanza excepciones comprobadas que Javalin no declara, por eso se captura Exception.
            datos = null;
        }
        // También es null si el cuerpo es el literal JSON "null".
        if (datos == null) {
            ctx.status(HttpStatus.BAD_REQUEST).json(new ResultadoReprogramacion(false, PETICION_MAL_FORMADA));
            return;
        }
        try {
            ResultadoReprogramacion resultado = controlador.reprogramarCita(ctx.pathParam("idCita"), datos);
            ctx.status(resultado.correcto() ? HttpStatus.OK : HttpStatus.BAD_REQUEST).json(resultado);
        } catch (IllegalStateException e) {
            // Los fallos de persistencia son internos; no se clasifican como petición inválida.
            ctx.status(HttpStatus.INTERNAL_SERVER_ERROR).json(new ResultadoReprogramacion(false,
                    ControladorReprogramacionCitas.ERROR_GUARDAR_CITA,
                    EstadoNotificacionReprogramacion.NO_APLICA));
        }
    }
}
