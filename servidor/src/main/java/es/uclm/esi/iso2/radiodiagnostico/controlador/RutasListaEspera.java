package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.DatosSetPrioridad;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ResultadoSetPrioridad;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import java.util.Objects;

public class RutasListaEspera implements Rutas {

    public static final String RUTA_RESUMENES = "/solicitudes/resumenes";
    public static final String RUTA_PRIORIDAD = "/solicitudes/prioridad";
    static final String PETICION_MAL_FORMADA = "La petición de prioridad no tiene un formato válido.";

    private final ControladorListaEspera controlador;

    public RutasListaEspera(ControladorListaEspera controlador) {
        this.controlador = Objects.requireNonNull(controlador, "El controlador es obligatorio");
    }

    @Override
    public void registrar(Javalin app) {
        app.get(RUTA_RESUMENES, ctx -> ctx.json(controlador.cargarSolicitudPendientes()));
        app.post(RUTA_PRIORIDAD, this::setPrioridad);
    }

    private void setPrioridad(Context ctx) {
        DatosSetPrioridad datos;
        try {
            datos = ctx.bodyAsClass(DatosSetPrioridad.class);
        } catch (Exception e) {
            ctx.status(HttpStatus.BAD_REQUEST)
                    .json(ResultadoSetPrioridad.error(PETICION_MAL_FORMADA));
            return;
        }

        ResultadoSetPrioridad resultado = controlador.setPrioridad(datos);
        HttpStatus estado = resultado.correcto() ? HttpStatus.OK
                : ControladorListaEspera.ERROR_GUARDAR_PRIORIDAD.equals(resultado.mensaje())
                        ? HttpStatus.INTERNAL_SERVER_ERROR : HttpStatus.BAD_REQUEST;
        ctx.status(estado).json(resultado);
    }
}
