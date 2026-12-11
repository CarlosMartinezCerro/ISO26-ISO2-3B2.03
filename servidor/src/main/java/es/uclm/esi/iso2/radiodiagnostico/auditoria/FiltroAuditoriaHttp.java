package es.uclm.esi.iso2.radiodiagnostico.auditoria;

import io.javalin.Javalin;
import io.javalin.http.Context;
import java.sql.SQLException;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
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
    private static final String ACTOR = FiltroAuditoriaHttp.class.getName() + ".actor";
    private static final System.Logger LOGGER = System.getLogger(FiltroAuditoriaHttp.class.getName());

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

    /** Devuelve la identidad confiable capturada una vez al inicio de esta petición. */
    public ActorAuditoria actor(Context ctx) {
        return ctx.attribute(ACTOR);
    }

    private void iniciar(Context ctx) {
        String ruta = ctx.matchedPath();
        String accion = accion(ctx.method().name(), ruta);
        if (accion == null) return;
        String recurso = recurso(ruta);
        if (recurso == null) return;

        String idOperacion = UUID.randomUUID().toString();
        ctx.attribute(ACTOR, obtenerActor(ctx));
        ctx.attribute(OPERACION, idOperacion);
        ctx.attribute(ACCION, accion);
        ctx.attribute(RECURSO, recurso);
        ctx.attribute(ID_RECURSO, idRecurso(ctx));
        try {
            servicio.registrar(evento(ctx, idOperacion, accion, recurso, ResultadoAuditoria.INICIADA,
                    "Petición funcional iniciada."));
        } catch (RuntimeException e) {
            registrarDiagnostico(idOperacion, e);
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
            registrarDiagnostico(idOperacion, e);
            ctx.status(503).json(Map.of("correcto", false,
                    "mensaje", "No se pudo confirmar la auditoría; el resultado de negocio puede haberse aplicado. "
                            + "Compruebe el recurso antes de repetir la operación."));
        }
    }

    private EventoAuditoria evento(Context ctx, String idOperacion, String accion, String recurso,
                                   ResultadoAuditoria resultado, String detalle) {
        ActorAuditoria actor = ctx.attribute(ACTOR);
        return EventoAuditoria.crear(idOperacion, reloj.instant(), actor, accion, recurso,
                ctx.attribute(ID_RECURSO), resultado, detalle);
    }

    private ActorAuditoria obtenerActor(Context ctx) {
        try {
            Optional<ActorAuditoria> actor = identidad.obtener(ctx);
            return actor == null ? null : actor.orElse(null);
        } catch (RuntimeException e) {
            LOGGER.log(System.Logger.Level.WARNING,
                    "Audit identity unavailable; actor stored as unknown ({0}).", e.getClass().getName());
            return null;
        }
    }

    private static void registrarDiagnostico(String idOperacion, RuntimeException error) {
        SQLException sql = buscarSQLException(error);
        LOGGER.log(System.Logger.Level.ERROR,
                "Audit persistence failed: operation={0}, exception={1}, sqlState={2}, sqlCode={3}.",
                idOperacion, error.getClass().getName(), sql == null ? "-" : sql.getSQLState(),
                sql == null ? "-" : Integer.toString(sql.getErrorCode()));
    }

    private static SQLException buscarSQLException(Throwable error) {
        List<Throwable> visitados = new ArrayList<>();
        for (Throwable causa = error; causa != null && !visitados.contains(causa); causa = causa.getCause()) {
            if (causa instanceof SQLException sql) return sql;
            visitados.add(causa);
        }
        return null;
    }
    private static String accion(String metodo, String ruta) {
        String m = metodo.toUpperCase(Locale.ROOT);
        String p = ruta == null ? "" : ruta.toLowerCase(Locale.ROOT);
        if (p.equals("/auditoria")) return "CONSULTAR_AUDITORIA";
        if (p.endsWith("/realizacion")) return "REGISTRAR_REALIZACION_PRUEBA";
        if (p.endsWith("/reprogramacion")) return "REPROGRAMAR_CITA";
        if (p.startsWith("/medicos/") && p.contains("/seguimientos/") && p.endsWith("/cancelacion")) {
            return "CANCELAR_REPETICION_SEGUIMIENTO";
        }
        if (p.startsWith("/medicos/") && p.contains("/solicitudes/") && p.endsWith("/cancelacion")) {
            return "CANCELAR_SOLICITUD";
        }
        if (p.startsWith("/citas/") && (p.endsWith("/cancelacion") || p.endsWith("/cancelacion-paciente"))) {
            return "CANCELAR_CITA";
        }
        if (p.endsWith("/cambios")) return "SOLICITAR_CAMBIO_CITA";
        if (p.endsWith("/confirmacion")) return "CONFIRMAR_CITA";
        if (p.equals("/citas/busqueda")) return "CONSULTAR_CITAS";
        if (p.equals("/solicitudes/prioridad") || (p.startsWith("/solicitudes/") && p.endsWith("/prioridad"))) {
            return m.equals("GET") ? "CONSULTAR_PRIORIDAD_SOLICITUD" : "CAMBIAR_PRIORIDAD_SOLICITUD";
        }
        if (p.equals("/solicitudes/prioridades")) return "CONSULTAR_PRIORIDADES_SOLICITUDES";
        if (p.equals("/solicitudes/pendientes")) return "CONSULTAR_SOLICITUDES_PENDIENTES";
        if (p.equals("/solicitudes/resumenes")) return "CONSULTAR_LISTA_ESPERA";
        if (p.equals("/pruebas-disponibles")) return "CONSULTAR_PRUEBAS_DISPONIBLES";
        if (p.equals("/admisiones")) return m.equals("GET") ? "CONSULTAR_ADMISIONES" : "REGISTRAR_ADMISION";
        if (p.equals("/informes-operativos")) return "GENERAR_INFORME_OPERATIVO";
        if (p.equals("/parametros")) return "CONSULTAR_PARAMETROS";
        if (p.startsWith("/parametros/")) return switch (m) {
            case "PUT", "POST" -> "MODIFICAR_PARAMETROS";
            case "DELETE" -> "RESTABLECER_PARAMETROS";
            default -> null;
        };
        if (p.equals("/citas/{idcita}/encuesta")) return "RESPONDER_ENCUESTA";
        if (p.startsWith("/medicos/") && p.contains("/agenda/")) {
            return switch (m) {
                case "GET" -> "CONSULTAR_AGENDA";
                case "PUT" -> "DEFINIR_AGENDA";
                case "DELETE" -> "CERRAR_AGENDA";
                default -> null;
            };
        }
        if (p.equals("/agenda")) return "CONSULTAR_AGENDA";
        if (p.equals("/roles")) return "CONSULTAR_ROLES";
        if (p.endsWith("/permisos")) return m.equals("DELETE") ? "RESTABLECER_PERMISOS" : "CONFIGURAR_PERMISOS";
        if (p.endsWith("/incidencias")) return m.equals("GET") ? "CONSULTAR_INCIDENCIAS" : "COMUNICAR_INCIDENCIA";
        if (p.endsWith("/notificaciones")) return m.equals("GET") ? "CONSULTAR_NOTIFICACIONES" : "ENVIAR_NOTIFICACION";
        if (p.equals("/informes") && m.equals("POST")) return "CREAR_INFORME";
        if (p.equals("/informes") && m.equals("GET")) return "CONSULTAR_INFORMES";
        if (p.equals("/informes/antecedentes")) return "CONSULTAR_ANTECEDENTES";
        if (p.startsWith("/pacientes/") && p.endsWith("/imagenes") && m.equals("GET")) {
            return "CONSULTAR_IMAGENES_PACIENTE";
        }
        if (p.equals("/imagenes") && m.equals("POST")) return "CREAR_IMAGEN";
        if (p.equals("/pacientes") && m.equals("POST")) return "REGISTRAR_PACIENTE";
        if (p.equals("/pacientes/{dni}")) {
            return switch (m) {
                case "GET" -> "CONSULTAR_PACIENTE";
                case "PUT", "PATCH" -> "MODIFICAR_PACIENTE";
                case "DELETE" -> "ELIMINAR_PACIENTE";
                default -> null;
            };
        }
        if (p.equals("/citas") && m.equals("POST")) return "ASIGNAR_CITA";
        if ((p.equals("/citas") || p.equals("/citas/busqueda")) && m.equals("GET")) return "CONSULTAR_CITAS";
        if (p.equals("/solicitudes") && m.equals("POST")) return "SOLICITAR_PRUEBA";
        if (p.equals("/seguimientos")) return m.equals("GET") ? "CONSULTAR_SEGUIMIENTOS" : "SOLICITAR_SEGUIMIENTO";
        if (p.equals("/historial")) return "CONSULTAR_HISTORIAL_PRUEBAS";
        if (p.startsWith("/informes/") && m.equals("GET")) return "CONSULTAR_INFORME";
        if (p.startsWith("/imagenes/") && m.equals("GET")) return "CONSULTAR_IMAGEN";
        if (p.startsWith("/citas/") && m.equals("GET")) return "CONSULTAR_CITA";
        if (p.startsWith("/medicos/") && p.endsWith("/solicitudes")) return "CONSULTAR_SOLICITUDES_MEDICO";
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
        if (normalizada.equals("/admisiones")) return "ADMISION";
        if (normalizada.equals("/informes-operativos")) return "INFORME_OPERATIVO";
        if (normalizada.startsWith("/parametros")) return "PARAMETRO";
        if (normalizada.startsWith("/pacientes")) {
            if (normalizada.contains("/notificaciones")) return "NOTIFICACION";
            if (normalizada.contains("/incidencias")) return "INCIDENCIA";
            if (normalizada.contains("/imagenes")) return "IMAGEN";
            return "PACIENTE";
        }
        if (normalizada.startsWith("/medicos/") && normalizada.contains("/seguimientos/")) return "SEGUIMIENTO";
        if (normalizada.startsWith("/medicos/") && normalizada.contains("/solicitudes")) return "SOLICITUD";
        if (normalizada.startsWith("/medicos/")) return "AGENDA";
        if (normalizada.equals("/agenda")) return "AGENDA";
        if (normalizada.startsWith("/informes/") && normalizada.contains("/notificaciones")) return "NOTIFICACION";
        if (normalizada.startsWith("/citas/") && normalizada.contains("/encuesta")) return "ENCUESTA";
        if (normalizada.startsWith("/citas/") && normalizada.contains("/realizacion")) return "PRUEBA";
        String primerSegmento = normalizada.substring(1).split("/", 2)[0];
        return switch (primerSegmento) {
            case "citas" -> "CITA";
            case "solicitudes" -> "SOLICITUD";
            case "seguimientos" -> "SEGUIMIENTO";
            case "pruebas-disponibles" -> "PRUEBA";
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
        String ruta = ctx.matchedPath();
        if (ruta != null && ruta.toLowerCase(Locale.ROOT).contains("/repeticiones/{idrepeticion}")) {
            return ctx.pathParam("idRepeticion");
        }
        if (ruta != null && ruta.equalsIgnoreCase("/medicos/{dniMedico}/agenda/{fecha}")) {
            return ctx.pathParam("dniMedico") + "/" + ctx.pathParam("fecha");
        }
        String id = ctx.pathParamMap().entrySet().stream()
                .filter(parametro -> parametro.getKey().toLowerCase(Locale.ROOT).startsWith("id"))
                .map(Map.Entry::getValue)
                .findFirst().orElse(null);
        if (id != null) return id;
        return ctx.pathParamMap().entrySet().stream()
                .filter(parametro -> parametro.getKey().toLowerCase(Locale.ROOT).startsWith("dni")
                        || parametro.getKey().equalsIgnoreCase("rol"))
                .map(Map.Entry::getValue)
                .findFirst().orElse(null);
    }
}
