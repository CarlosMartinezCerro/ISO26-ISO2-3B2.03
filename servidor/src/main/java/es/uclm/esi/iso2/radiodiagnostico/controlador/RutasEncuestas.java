package es.uclm.esi.iso2.radiodiagnostico.controlador;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.DatosEncuesta;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.ResultadoEncuesta;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import java.util.Objects;

/**
 * Ruta REST del CdU9 (D-009): {@code POST /citas/{idCita}/encuesta} con
 * {@code {"dniPaciente", "atencion", "puntualidad", "instalaciones", "informacion", "comentario"}}.
 * Responde 201 si se guarda y 400 si se rechaza.
 */
public class RutasEncuestas implements Rutas {

    public static final String RUTA = "/citas/{idCita}/encuesta";
    static final String PETICION_MAL_FORMADA = "La encuesta no tiene un formato válido.";
    /**
     * PF-2: Jackson convierte por defecto 3.5 en 3; una valoración con decimales no es una valoración, así que
     * el cuerpo se lee con un lector que no admite decimales en los campos enteros.
     */
    private static final ObjectMapper LECTOR = new ObjectMapper()
            .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT);

    private final ControladorEncuestas controlador;

    public RutasEncuestas(ControladorEncuestas controlador) {
        this.controlador = Objects.requireNonNull(controlador, "El controlador es obligatorio");
    }

    @Override
    public void registrar(Javalin app) {
        app.post(RUTA, this::responder);
    }

    private void responder(Context ctx) {
        DatosEncuesta datos;
        try {
            datos = LECTOR.readValue(ctx.body(), DatosEncuesta.class);
        } catch (Exception e) {
            // Jackson lanza excepciones comprobadas que Javalin no declara, por eso se captura Exception.
            ctx.status(HttpStatus.BAD_REQUEST).json(new ResultadoEncuesta(false, PETICION_MAL_FORMADA, null));
            return;
        }
        if (datos == null) {
            ctx.status(HttpStatus.BAD_REQUEST).json(new ResultadoEncuesta(false, PETICION_MAL_FORMADA, null));
            return;
        }
        ResultadoEncuesta resultado = controlador.responder(ctx.pathParam("idCita"), datos);
        ctx.status(resultado.correcto() ? HttpStatus.CREATED : HttpStatus.BAD_REQUEST).json(resultado);
    }
}
