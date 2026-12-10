package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoConsultaAgenda;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoConsultaSolicitudes;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.EstadoSolicitud;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Objects;

/**
 * API REST del CdU14 (D-009). Las respuestas tienen la misma forma que la consulta del CdU11.
 *
 * <pre>
 * GET /medicos/{dniMedico}/solicitudes?estado=PENDIENTE    (estado opcional: PENDIENTE, CITADA o CANCELADA)
 *   respuesta: {"correcto", "mensaje", "solicitudes": [...]}
 *
 * GET /agenda?desde=aaaa-mm-dd&amp;hasta=aaaa-mm-dd
 *   respuesta: {"correcto", "mensaje", "citas": [...]}
 *
 * 200 si la consulta es válida (aunque no haya resultados), 400 si se rechaza
 * y 500 si falla la base de datos.
 * </pre>
 *
 * Ninguna ruta empieza por {@code /citas/}: así no depende del orden de registro respecto a
 * {@code GET /citas/{idCita}} del CdU20.
 */
public class RutasConsultaEstado implements Rutas {

    public static final String RUTA_SOLICITUDES_MEDICO = "/medicos/{dniMedico}/solicitudes";
    public static final String RUTA_AGENDA = "/agenda";
    static final String PETICION_MAL_FORMADA = "La petición de consulta no tiene un formato válido.";

    private final ControladorConsultaEstado controlador;

    public RutasConsultaEstado(ControladorConsultaEstado controlador) {
        this.controlador = Objects.requireNonNull(controlador, "El controlador es obligatorio");
    }

    @Override
    public void registrar(Javalin app) {
        app.get(RUTA_SOLICITUDES_MEDICO, this::consultarSolicitudes);
        app.get(RUTA_AGENDA, this::consultarAgenda);
    }

    private void consultarSolicitudes(Context ctx) {
        EstadoSolicitud estado;
        try {
            estado = estado(ctx.queryParam("estado"));
        } catch (IllegalArgumentException e) {
            ctx.status(HttpStatus.BAD_REQUEST).json(ResultadoConsultaSolicitudes.error(PETICION_MAL_FORMADA));
            return;
        }
        try {
            es.uclm.esi.iso2.radiodiagnostico.autenticacion.IdentidadAutenticada identidad =
                    ctx.attribute("identidadAutenticada");
            String dniMedico = identidad == null
                    ? ctx.pathParam("dniMedico")
                    : identidad.dniFuncional();
            ResultadoConsultaSolicitudes resultado =
                    controlador.consultarSolicitudes(dniMedico, estado);
            ctx.status(resultado.correcto() ? HttpStatus.OK : HttpStatus.BAD_REQUEST).json(resultado);
        } catch (IllegalStateException e) {
            // Fallo de la base de datos: no se muestran detalles internos al cliente.
            ctx.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .json(ResultadoConsultaSolicitudes.error(ControladorConsultaEstado.ERROR_SOLICITUDES));
        }
    }

    private void consultarAgenda(Context ctx) {
        LocalDate desde;
        LocalDate hasta;
        try {
            desde = fecha(ctx.queryParam("desde"));
            hasta = fecha(ctx.queryParam("hasta"));
        } catch (DateTimeParseException e) {
            ctx.status(HttpStatus.BAD_REQUEST).json(ResultadoConsultaAgenda.error(PETICION_MAL_FORMADA));
            return;
        }
        try {
            es.uclm.esi.iso2.radiodiagnostico.autenticacion.IdentidadAutenticada identidad =
                    ctx.attribute("identidadAutenticada");
            ResultadoConsultaAgenda resultado = identidad == null
                    ? controlador.consultarAgenda(desde, hasta)
                    : controlador.consultarAgenda(identidad.dniFuncional(), desde, hasta);
            ctx.status(resultado.correcto() ? HttpStatus.OK : HttpStatus.BAD_REQUEST).json(resultado);
        } catch (IllegalStateException e) {
            ctx.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .json(ResultadoConsultaAgenda.error(ControladorConsultaEstado.ERROR_AGENDA));
        }
    }

    /** Sin estado (o vacío) son todas; un estado que no existe es una petición mal formada. */
    private static EstadoSolicitud estado(String texto) {
        return texto == null || texto.isBlank()
                ? null
                : EstadoSolicitud.valueOf(texto.trim().toUpperCase(Locale.ROOT));
    }

    /**
     * Sin fecha (o vacía) es null, y el servicio responde que es obligatoria.
     * {@link LocalDate#parse} usa ISO_LOCAL_DATE, que es estricto: rechaza el 31/02.
     */
    private static LocalDate fecha(String texto) {
        return texto == null || texto.isBlank() ? null : LocalDate.parse(texto.trim());
    }
}
