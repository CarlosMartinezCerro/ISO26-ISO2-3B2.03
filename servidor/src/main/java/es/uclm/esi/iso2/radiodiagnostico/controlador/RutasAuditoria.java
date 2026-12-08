package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.auditoria.ActorAuditoria;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.FiltroAuditoriaHttp;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.FiltrosAuditoria;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.ProveedorIdentidadAuditoria;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.ServicioAuditoria;
import io.javalin.Javalin;
import io.javalin.http.Context;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/** Consulta REST de auditoría; la identidad procede solo de un proveedor del servidor. */
public class RutasAuditoria implements Rutas {
    public static final String RUTA_AUDITORIA = "/auditoria";

    private final ControladorAuditoria controlador;
    private final ServicioAuditoria servicio;
    private final ProveedorIdentidadAuditoria proveedorIdentidad;

    public RutasAuditoria(ControladorAuditoria controlador, ServicioAuditoria servicio,
                          ProveedorIdentidadAuditoria proveedorIdentidad) {
        this.controlador = Objects.requireNonNull(controlador, "El controlador es obligatorio");
        this.servicio = Objects.requireNonNull(servicio, "El servicio de auditoría es obligatorio");
        this.proveedorIdentidad = Objects.requireNonNull(proveedorIdentidad, "El proveedor de identidad es obligatorio");
    }

    @Override
    public void registrar(Javalin app) {
        new FiltroAuditoriaHttp(servicio, proveedorIdentidad).registrar(app);
        app.get(RUTA_AUDITORIA, this::consultar);
    }

    private void consultar(Context ctx) {
        Optional<ActorAuditoria> identidad;
        try {
            identidad = proveedorIdentidad.obtener(ctx);
        } catch (RuntimeException e) {
            identidad = Optional.empty();
        }
        ControladorAuditoria.Respuesta respuesta;
        try {
            FiltrosAuditoria filtros = new FiltrosAuditoria(
                    instante(ctx.queryParam("desde")), instante(ctx.queryParam("hasta")),
                    ctx.queryParam("accion"), ctx.queryParam("recurso"), ctx.queryParam("resultado"),
                    ctx.queryParam("actor"), entero(ctx.queryParam("pagina"), 0),
                    entero(ctx.queryParam("tamanoPagina"), 25));
            respuesta = controlador.consultar(filtros, identidad.orElse(null));
        } catch (IllegalArgumentException e) {
            respuesta = new ControladorAuditoria.Respuesta(400,
                    es.uclm.esi.iso2.radiodiagnostico.auditoria.ResultadoConsultaAuditoria.error(e.getMessage()));
        }
        ctx.status(respuesta.codigo()).json(respuesta.cuerpo());
    }

    private static Instant instante(String valor) {
        if (valor == null || valor.isBlank()) return null;
        try {
            return Instant.parse(valor.trim());
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Las fechas deben usar formato ISO-8601 con zona horaria.");
        }
    }

    private static int entero(String valor, int porDefecto) {
        if (valor == null || valor.isBlank()) return porDefecto;
        try {
            return Integer.parseInt(valor.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Los parámetros de paginación deben ser números enteros.");
        }
    }
}
