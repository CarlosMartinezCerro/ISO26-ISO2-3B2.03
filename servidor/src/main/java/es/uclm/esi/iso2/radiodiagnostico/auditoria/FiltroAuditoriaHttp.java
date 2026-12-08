package es.uclm.esi.iso2.radiodiagnostico.auditoria;

import io.javalin.Javalin;
import io.javalin.http.Context;
import java.time.Clock;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Audita una vez cada petición funcional reconocida, antes y después de su ejecución. */
public class FiltroAuditoriaHttp {
    private static final String OPERACION = FiltroAuditoriaHttp.class.getName() + ".operacion";
    private static final String ACCION = FiltroAuditoriaHttp.class.getName() + ".accion";
    private static final String RECURSO = FiltroAuditoriaHttp.class.getName() + ".recurso";
    private static final String ID_RECURSO = FiltroAuditoriaHttp.class.getName() + ".idRecurso";

    private final ServicioAuditoria servicio;
    private final ProveedorIdentidadAuditoria identidad;
    private final Clock reloj;

    public FiltroAuditoriaHttp(ServicioAuditoria servicio, ProveedorIdentidadAuditoria identidad) {
        this(servicio, identidad, Clock.systemUTC());
    }

    public FiltroAuditoriaHttp(ServicioAuditoria servicio, ProveedorIdentidadAuditoria identidad, Clock reloj) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de auditoría es obligatorio");
        this.identidad = Objects.requireNonNull(identidad, "El proveedor de identidad es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    public void registrar(Javalin app) {
        app.beforeMatched(this::iniciar);
        app.afterMatched(this::finalizar);
    }

    private void iniciar(Context ctx) {
        String ruta = ctx.matchedPath();
        String accion = accion(ctx.method().name(), ruta);
        if (accion == null) return;
        String recurso = recurso(ruta);
        if (recurso == null) return;

        String idOperacion = UUID.randomUUID().toString();
        ctx.attribute(OPERACION, idOperacion);
        ctx.attribute(ACCION, accion);
        ctx.attribute(RECURSO, recurso);
        ctx.attribute(ID_RECURSO, idRecurso(ctx));
        try {
            servicio.registrar(evento(ctx, idOperacion, accion, recurso, ResultadoAuditoria.INICIADA,
                    "Petición funcional iniciada."));
        } catch (RuntimeException e) {
            ctx.status(503).json(Map.of("correcto", false,
                    "mensaje", "La operación no se ejecutó porque no se pudo registrar su auditoría."));
            ctx.skipRemainingHandlers();
            ctx.attribute(OPERACION, null);
        }
    }

    private void finalizar(Context ctx) {
        String idOperacion = ctx.attribute(OPERACION);
        if (idOperacion == null) return;
        String accion = ctx.attribute(ACCION);
        String recurso = ctx.attribute(RECURSO);
        ResultadoAuditoria resultado = ctx.statusCode() < 400 ? ResultadoAuditoria.EXITOSA
                : ctx.statusCode() < 500 ? ResultadoAuditoria.RECHAZADA : ResultadoAuditoria.ERROR;
        try {
            servicio.registrar(evento(ctx, idOperacion, accion, recurso, resultado,
                    "Petición funcional finalizada con HTTP " + ctx.statusCode() + "."));
        } catch (RuntimeException e) {
            System.err.println("No se pudo persistir el resultado de auditoría de la operación " + idOperacion);
            ctx.status(503).json(Map.of("correcto", false,
                    "mensaje", "No se pudo confirmar la auditoría; el resultado de negocio puede haberse aplicado. "
                            + "Compruebe el recurso antes de repetir la operación."));
        }
    }

    private EventoAuditoria evento(Context ctx, String idOperacion, String accion, String recurso,
                                   ResultadoAuditoria resultado, String detalle) {
        Optional<ActorAuditoria> actor;
        try {
            actor = identidad.obtener(ctx);
        } catch (RuntimeException e) {
            actor = Optional.empty();
        }
        return EventoAuditoria.crear(idOperacion, reloj.instant(), actor.orElse(null), accion, recurso,
                ctx.attribute(ID_RECURSO), resultado, detalle);
    }

    private static String accion(String metodo, String ruta) {
        String m = metodo.toUpperCase(Locale.ROOT);
        String p = ruta == null ? "" : ruta.toLowerCase(Locale.ROOT);
        if (p.contains("/realizacion")) return "REGISTRAR_REALIZACION_PRUEBA";
        if (p.contains("/reprogramacion")) return "REPROGRAMAR_CITA";
        if (p.contains("/cancelacion")) return "CANCELAR_CITA";
        if (p.contains("/confirmacion")) return "CONFIRMAR_CITA";
        if (p.contains("/prioridad")) return "CAMBIAR_PRIORIDAD_SOLICITUD";
        if (p.contains("/encuesta")) return "RESPONDER_ENCUESTA";
        if (p.contains("/agenda")) return m.equals("GET") ? "CONSULTAR_AGENDA" : "GESTIONAR_AGENDA";
        if (p.contains("/roles")) return m.equals("GET") ? "CONSULTAR_ROLES" : "CONFIGURAR_PERMISOS";
        if (p.contains("/incidencias")) return m.equals("GET") ? "CONSULTAR_INCIDENCIAS" : "COMUNICAR_INCIDENCIA";
        if (p.contains("/notificaciones")) return m.equals("GET") ? "CONSULTAR_NOTIFICACIONES" : "ENVIAR_NOTIFICACION";
        if (p.contains("/informes") && m.equals("POST")) return "CREAR_INFORME";
        if (p.contains("/imagenes") && m.equals("POST")) return "CREAR_IMAGEN";
        if (p.contains("/citas") && m.equals("POST")) return "GESTIONAR_CITA";
        if (p.contains("/solicitudes") && m.equals("POST")) return "GESTIONAR_SOLICITUD";
        return switch (m) {
            case "GET", "HEAD" -> "CONSULTAR";
            case "POST" -> "CREAR_O_REGISTRAR";
            case "PUT", "PATCH" -> "MODIFICAR";
            case "DELETE" -> "ELIMINAR";
            default -> null;
        };
    }

    private static String recurso(String ruta) {
        if (ruta == null || ruta.isBlank()) return null;
        String normalizada = ruta.toLowerCase(Locale.ROOT);
        if (normalizada.startsWith("/auditoria")) return "AUDITORIA";
        if (normalizada.startsWith("/pacientes")) {
            if (normalizada.contains("/notificaciones")) return "NOTIFICACION";
            if (normalizada.contains("/incidencias")) return "INCIDENCIA";
            if (normalizada.contains("/imagenes")) return "IMAGEN";
            return "PACIENTE";
        }
        if (normalizada.startsWith("/medicos/") && normalizada.contains("/solicitudes")) return "SOLICITUD";
        if (normalizada.startsWith("/medicos/")) return "AGENDA";
        if (normalizada.equals("/agenda")) return "CITA";
        if (normalizada.startsWith("/informes/") && normalizada.contains("/notificaciones")) return "NOTIFICACION";
        if (normalizada.startsWith("/citas/") && normalizada.contains("/encuesta")) return "ENCUESTA";
        if (normalizada.startsWith("/citas/") && normalizada.contains("/realizacion")) return "PRUEBA";
        String primerSegmento = normalizada.substring(1).split("/", 2)[0];
        return switch (primerSegmento) {
            case "citas" -> "CITA";
            case "solicitudes", "seguimientos", "pruebas-disponibles" -> "SOLICITUD";
            case "informes", "antecedentes" -> "INFORME";
            case "imagenes" -> "IMAGEN";
            case "historial", "historial-pruebas", "pruebas-historicas" -> "PRUEBA";
            case "roles" -> "ROL";
            case "encuestas" -> "ENCUESTA";
            case "notificaciones" -> "NOTIFICACION";
            case "incidencias" -> "INCIDENCIA";
            default -> null;
        };
    }

    private static String idRecurso(Context ctx) {
        return ctx.pathParamMap().entrySet().stream()
                .filter(parametro -> parametro.getKey().toLowerCase(Locale.ROOT).startsWith("id")
                        || parametro.getKey().toLowerCase(Locale.ROOT).startsWith("dni")
                        || parametro.getKey().equalsIgnoreCase("rol")
                        || parametro.getKey().equalsIgnoreCase("fecha"))
                .map(Map.Entry::getValue)
                .findFirst().orElse(null);
    }
}
