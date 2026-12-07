package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.DatosCambioPrioridad;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ResultadoCambioPrioridad;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ResultadoConsultaPrioridades;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudNoEncontradaException;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import java.util.Locale;
import java.util.Objects;

/**
 * API REST del CdU30 (D-009).
 *
 * <pre>
 * GET /solicitudes/prioridades?prioridad=URGENTE      (prioridad opcional)
 *   respuesta: {"correcto", "mensaje", "solicitudes": [...]}  con 200, 400 (prioridad desconocida) o 500
 *
 * PUT /solicitudes/{idSolicitud}/prioridad
 *   cuerpo:    {"prioridad", "motivo"}
 *   respuesta: {"correcto", "mensaje"}  con 200 si se cambia, 400 si se rechaza,
 *              404 si no existe la solicitud y 500 si falla la base de datos
 * </pre>
 *
 * No usa {@code GET /solicitudes/pendientes}, que es la cola sin filtro del CdU25, ni las rutas del
 * CdU29 ({@code /solicitudes/resumenes} y {@code POST /solicitudes/prioridad}).
 */
public class RutasGestionPrioridades implements Rutas {

    public static final String RUTA_PRIORIDADES = "/solicitudes/prioridades";
    public static final String RUTA_CAMBIO_PRIORIDAD = "/solicitudes/{idSolicitud}/prioridad";
    static final String PETICION_MAL_FORMADA = "La petición de prioridad no tiene un formato válido.";

    private final ControladorGestionPrioridades controlador;

    public RutasGestionPrioridades(ControladorGestionPrioridades controlador) {
        this.controlador = Objects.requireNonNull(controlador, "El controlador es obligatorio");
    }

    @Override
    public void registrar(Javalin app) {
        // TODO(permisos): cuando exista el inicio de sesión, permitir estas rutas solo al personal administrativo.
        app.get(RUTA_PRIORIDADES, this::consultarPendientes);
        app.put(RUTA_CAMBIO_PRIORIDAD, this::cambiarPrioridad);
    }

    private void consultarPendientes(Context ctx) {
        PrioridadSolicitud prioridad;
        try {
            prioridad = prioridad(ctx.queryParam("prioridad"));
        } catch (IllegalArgumentException e) {
            ctx.status(HttpStatus.BAD_REQUEST).json(ResultadoConsultaPrioridades.error(PETICION_MAL_FORMADA));
            return;
        }
        try {
            ctx.json(controlador.consultarPendientes(prioridad));
        } catch (IllegalStateException e) {
            // Fallo de la base de datos: no se muestran detalles internos al cliente.
            ctx.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .json(ResultadoConsultaPrioridades.error(ControladorGestionPrioridades.ERROR_CONSULTA));
        }
    }

    private void cambiarPrioridad(Context ctx) {
        DatosCambioPrioridad datos;
        try {
            datos = ctx.bodyAsClass(DatosCambioPrioridad.class);
        } catch (Exception e) {
            // Jackson lanza excepciones comprobadas (JSON inválido, prioridad que no existe...)
            // que Javalin no declara, por eso se captura Exception.
            datos = null;
        }
        // También es null si el cuerpo es el literal JSON "null".
        if (datos == null) {
            ctx.status(HttpStatus.BAD_REQUEST).json(ResultadoCambioPrioridad.error(PETICION_MAL_FORMADA));
            return;
        }
        try {
            ResultadoCambioPrioridad resultado = controlador.cambiarPrioridad(ctx.pathParam("idSolicitud"), datos);
            ctx.status(resultado.correcto() ? HttpStatus.OK : HttpStatus.BAD_REQUEST).json(resultado);
        } catch (SolicitudNoEncontradaException e) {
            ctx.status(HttpStatus.NOT_FOUND).json(ResultadoCambioPrioridad.error(e.getMessage()));
        } catch (IllegalStateException e) {
            ctx.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .json(ResultadoCambioPrioridad.error(ControladorGestionPrioridades.ERROR_CAMBIO));
        }
    }

    /** Sin prioridad (o vacía) son todas; una que no existe es una petición mal formada. */
    private static PrioridadSolicitud prioridad(String texto) {
        return texto == null || texto.isBlank()
                ? null
                : PrioridadSolicitud.valueOf(texto.trim().toUpperCase(Locale.ROOT));
    }
}
