package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.Servidor;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.ActorAuditoria;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.AuditoriaRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.EventoAuditoria;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.FiltrosAuditoria;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.AuditoriaRepositorioNoDisponible;
import es.uclm.esi.iso2.radiodiagnostico.controlador.Rutas;
import es.uclm.esi.iso2.radiodiagnostico.rol.RolRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.rol.ServicioRolesImpl;
import io.javalin.Javalin;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("CdU35 · RutasAuditoria · integración HTTP")
class RutasAuditoriaCdU35Test {
    private Javalin app;
    private MemoriaFalsa repositorio;

    @AfterEach void detener() { if (app != null) app.stop(); }

    @Test
    @DisplayName("AR-DC-01: sin identidad confiable devuelve 401")
    void sinIdentidadNoConsulta() throws Exception {
        iniciar(ctx -> Optional.empty(), repositorio = new MemoriaFalsa());

        HttpResponse<String> respuesta = enviar("/auditoria?actor=admin-1&rol=ADMINISTRADOR");

        assertEquals(401, respuesta.statusCode());
        assertTrue(respuesta.body().contains("identidad autenticada"));
        assertEquals(2, repositorio.eventos.size());
        assertEquals(null, repositorio.eventos.getFirst().actor());
        assertEquals(es.uclm.esi.iso2.radiodiagnostico.auditoria.ResultadoAuditoria.RECHAZADA,
                repositorio.eventos.getLast().resultado());
    }

    @Test
    @DisplayName("AR-DC-02: identidad sin permiso devuelve 403")
    void rolSinPermisoDenegado() throws Exception {
        iniciar(ctx -> Optional.of(new ActorAuditoria("med-1", "MEDICO")), repositorio = new MemoriaFalsa());

        HttpResponse<String> respuesta = enviar("/auditoria");

        assertEquals(403, respuesta.statusCode());
        assertTrue(respuesta.body().contains("no tiene permiso"));
        assertEquals(2, repositorio.eventos.size());
        assertEquals(es.uclm.esi.iso2.radiodiagnostico.auditoria.ResultadoAuditoria.RECHAZADA,
                repositorio.eventos.getLast().resultado());
    }

    @Test
    @DisplayName("AR-EU-01: administrador autorizado consulta filtros y paginación")
    void administradorConsultaPagina() throws Exception {
        repositorio = new MemoriaFalsa();
        repositorio.guardar(EventoAuditoria.crear("op-previa", java.time.Instant.EPOCH, null,
                "CONSULTAR", "CITA", "cita-1", es.uclm.esi.iso2.radiodiagnostico.auditoria.ResultadoAuditoria.EXITOSA,
                "evento de prueba"));
        iniciar(ctx -> Optional.of(new ActorAuditoria("admin-1", "ADMINISTRADOR")), repositorio);

        HttpResponse<String> respuesta = enviar("/auditoria?pagina=0&tamanoPagina=1&recurso=CITA");

        assertEquals(200, respuesta.statusCode());
        assertTrue(respuesta.body().contains("evento de prueba"));
        assertTrue(respuesta.body().contains("\"total\":1"));
    }

    @Test
    @DisplayName("AR-DC-03: conserva la identidad del proveedor y no interpreta parámetros como actor")
    void identidadConfiableSeCapturaUnaVez() throws Exception {
        repositorio = new MemoriaFalsa();
        AtomicInteger llamadasIdentidad = new AtomicInteger();
        iniciar(ctx -> {
            llamadasIdentidad.incrementAndGet();
            return Optional.of(new ActorAuditoria("admin-real", "ADMINISTRADOR"));
        }, repositorio);

        HttpResponse<String> respuesta = enviar("/auditoria?actor=admin-falso&rol=MEDICO");

        assertEquals(200, respuesta.statusCode());
        assertEquals(1, llamadasIdentidad.get());
        assertEquals(2, repositorio.eventos.size());
        assertEquals("admin-real", repositorio.eventos.get(0).actor());
        assertEquals("ADMINISTRADOR", repositorio.eventos.get(1).rolActor());
    }

    @Test
    @DisplayName("AR-CE-01: filtro mal formado devuelve 400")
    void fechaMalFormadaDevuelve400() throws Exception {
        iniciar(ctx -> Optional.of(new ActorAuditoria("admin-1", "ADMINISTRADOR")), repositorio = new MemoriaFalsa());

        HttpResponse<String> respuesta = enviar("/auditoria?desde=ayer");

        assertEquals(400, respuesta.statusCode());
        assertTrue(respuesta.body().contains("ISO-8601"));
        assertEquals(es.uclm.esi.iso2.radiodiagnostico.auditoria.ResultadoAuditoria.RECHAZADA,
                repositorio.eventos.getLast().resultado());
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 404})
    @DisplayName("AR-DC-04: errores funcionales 4xx quedan como RECHAZADA")
    void respuestasClienteSeClasificanComoRechazadas(int codigo) throws Exception {
        var servicio = new es.uclm.esi.iso2.radiodiagnostico.auditoria.ServicioAuditoriaImpl(
                repositorio = new MemoriaFalsa(), new ServicioRolesImpl(new RolRepositorioEnMemoria()));
        var auditoria = new RutasAuditoria(new ControladorAuditoria(servicio), servicio, ctx -> Optional.empty());
        Rutas recurso = app -> app.get("/pacientes/{dni}", ctx -> ctx.status(codigo).result("rechazado"));
        app = Servidor.crear(recurso, auditoria).start(0);

        HttpResponse<String> respuesta = enviar("/pacientes/PAC-1");

        assertEquals(codigo, respuesta.statusCode());
        assertEquals(2, repositorio.eventos.size());
        assertEquals(es.uclm.esi.iso2.radiodiagnostico.auditoria.ResultadoAuditoria.RECHAZADA,
                repositorio.eventos.getLast().resultado());
    }

    @Test
    @DisplayName("AR-CE-02: si no se puede persistir auditoría, no ejecuta la operación y devuelve 503")
    void auditoriaNoDisponibleBloqueaOperacion() throws Exception {
        AtomicBoolean operacionEjecutada = new AtomicBoolean(false);
        var servicio = new es.uclm.esi.iso2.radiodiagnostico.auditoria.ServicioAuditoriaImpl(
                new AuditoriaRepositorioNoDisponible(), new ServicioRolesImpl(new RolRepositorioEnMemoria()));
        var rutasAuditoria = new RutasAuditoria(new ControladorAuditoria(servicio), servicio,
                ctx -> Optional.empty());
        Rutas recurso = appRutas -> appRutas.get("/pacientes/{dni}", ctx -> {
            operacionEjecutada.set(true);
            ctx.result("paciente");
        });
        app = Servidor.crear(recurso, rutasAuditoria).start(0);

        HttpResponse<String> respuesta = enviar("/pacientes/123");

        assertEquals(503, respuesta.statusCode());
        assertTrue(respuesta.body().contains("auditoría"));
        assertFalse(operacionEjecutada.get());
    }

    private void iniciar(es.uclm.esi.iso2.radiodiagnostico.auditoria.ProveedorIdentidadAuditoria identidad,
                         MemoriaFalsa repositorioAuditoria) {
        var servicio = new es.uclm.esi.iso2.radiodiagnostico.auditoria.ServicioAuditoriaImpl(
                repositorioAuditoria, new ServicioRolesImpl(new RolRepositorioEnMemoria()));
        var rutasAuditoria = new RutasAuditoria(new ControladorAuditoria(servicio), servicio, identidad);
        Rutas recurso = app -> app.get("/pacientes/{dni}", ctx -> ctx.result("paciente"));
        app = Servidor.crear(recurso, rutasAuditoria).start(0);
    }

    private HttpResponse<String> enviar(String ruta) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + app.port() + ruta)).GET().build();
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static final class MemoriaFalsa implements AuditoriaRepositorio {
        final List<EventoAuditoria> eventos = new ArrayList<>();
        @Override public synchronized void guardar(EventoAuditoria evento) { eventos.add(evento); }
        @Override public synchronized List<EventoAuditoria> buscar(FiltrosAuditoria filtros) {
            return eventos.stream()
                    .filter(e -> filtros.recurso() == null || filtros.recurso().equals(e.recurso()))
                    .filter(e -> filtros.accion() == null || filtros.accion().equals(e.accion()))
                    .skip((long) filtros.pagina() * filtros.tamanoPagina())
                    .limit(filtros.tamanoPagina()).toList();
        }
        @Override public synchronized long contar(FiltrosAuditoria filtros) {
            return eventos.stream().filter(e -> filtros.recurso() == null || filtros.recurso().equals(e.recurso()))
                    .filter(e -> filtros.accion() == null || filtros.accion().equals(e.accion())).count();
        }
    }
}
