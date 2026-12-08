package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.configuracion.DatosHorario;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.DatosTipoPrueba;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.ResultadoConfiguracion;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.ResultadoParametros;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.TipoPruebaNoEncontradoException;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * API REST del CdU33 (D-009, D-026).
 *
 * <pre>
 * GET    /parametros                          -> {"correcto", "mensaje", "horario", "tiposPrueba"}  200 o 500
 * PUT    /parametros/horario                  cuerpo {"horaApertura": "08:00", "horaCierre": "20:00", "duracionMinutos": 30}
 * DELETE /parametros/horario                  (vuelve al horario por defecto)
 * POST   /parametros/tipos-prueba             cuerpo {"nombre", "admiteSeguimiento"}
 * PUT    /parametros/tipos-prueba/{nombre}    cuerpo {"disponible", "admiteSeguimiento"}
 *   respuesta de los cambios: {"correcto", "mensaje"}  con 200 si se cambia, 400 si se rechaza,
 *   404 si no existe el tipo de prueba y 500 si falla la base de datos
 * </pre>
 *
 * Ninguna otra ruta empieza por {@code /parametros}.
 */
public class RutasConfiguracion implements Rutas {

    public static final String RUTA_PARAMETROS = "/parametros";
    public static final String RUTA_HORARIO = "/parametros/horario";
    public static final String RUTA_TIPOS_PRUEBA = "/parametros/tipos-prueba";
    public static final String RUTA_TIPO_PRUEBA = "/parametros/tipos-prueba/{nombre}";
    static final String PETICION_MAL_FORMADA = "La petición de configuración no tiene un formato válido.";

    private final ControladorConfiguracion controlador;

    public RutasConfiguracion(ControladorConfiguracion controlador) {
        this.controlador = Objects.requireNonNull(controlador, "El controlador es obligatorio");
    }

    @Override
    public void registrar(Javalin app) {
        // TODO(permisos): cuando exista el inicio de sesión, permitir estas rutas solo al administrador.
        app.get(RUTA_PARAMETROS, this::consultar);
        app.put(RUTA_HORARIO, ctx -> {
            DatosHorario datos = leer(ctx, DatosHorario.class);
            if (datos != null) {
                cambiar(ctx, () -> controlador.cambiarHorario(datos));
            }
        });
        app.delete(RUTA_HORARIO, ctx -> cambiar(ctx, controlador::restablecerHorario));
        app.post(RUTA_TIPOS_PRUEBA, ctx -> {
            DatosTipoPrueba datos = leer(ctx, DatosTipoPrueba.class);
            if (datos != null) {
                cambiar(ctx, () -> controlador.darDeAltaTipoPrueba(datos));
            }
        });
        app.put(RUTA_TIPO_PRUEBA, ctx -> {
            DatosTipoPrueba datos = leer(ctx, DatosTipoPrueba.class);
            if (datos != null) {
                cambiar(ctx, () -> controlador.modificarTipoPrueba(ctx.pathParam("nombre"), datos));
            }
        });
    }

    private void consultar(Context ctx) {
        try {
            ctx.json(controlador.consultar());
        } catch (IllegalStateException e) {
            // Fallo de la base de datos: no se muestran detalles internos al cliente.
            ctx.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .json(ResultadoParametros.error(ControladorConfiguracion.ERROR_CONSULTA));
        }
    }

    /** Lee el cuerpo; si no se puede leer o es el literal JSON "null", responde 400 y devuelve null. */
    private static <T> T leer(Context ctx, Class<T> tipo) {
        T datos;
        try {
            datos = ctx.bodyAsClass(tipo);
        } catch (Exception e) {
            // Jackson lanza excepciones comprobadas (JSON inválido, hora mal escrita...) que Javalin no declara.
            datos = null;
        }
        if (datos == null) {
            ctx.status(HttpStatus.BAD_REQUEST).json(ResultadoConfiguracion.error(PETICION_MAL_FORMADA));
        }
        return datos;
    }

    private static void cambiar(Context ctx, Supplier<ResultadoConfiguracion> accion) {
        try {
            ResultadoConfiguracion resultado = accion.get();
            ctx.status(resultado.correcto() ? HttpStatus.OK : HttpStatus.BAD_REQUEST).json(resultado);
        } catch (TipoPruebaNoEncontradoException e) {
            ctx.status(HttpStatus.NOT_FOUND).json(ResultadoConfiguracion.error(e.getMessage()));
        } catch (IllegalStateException e) {
            ctx.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .json(ResultadoConfiguracion.error(ControladorConfiguracion.ERROR_CAMBIO));
        }
    }
}
