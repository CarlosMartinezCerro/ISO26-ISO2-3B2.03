package es.uclm.esi.iso2.radiodiagnostico.auditoria;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.Servidor;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorAuditoria;
import es.uclm.esi.iso2.radiodiagnostico.controlador.Rutas;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasAuditoria;
import es.uclm.esi.iso2.radiodiagnostico.rol.RolRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.rol.ServicioRolesImpl;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("CdU35 · filtro de auditoría HTTP")
class FiltroAuditoriaHttpTest {
    private io.javalin.Javalin app;
    private final ListaAuditoria repositorio = new ListaAuditoria();

    @AfterEach void detener() { if (app != null) app.stop(); }

    @Test
    @DisplayName("IA-EU-01: guarda inicio y resultado de una ruta clínica")
    void guardaDosEventosPorOperacion() throws Exception {
        app = crearApp(repositorio);
        HttpResponse<String> respuesta = enviar("/pacientes/123");

        assertEquals(200, respuesta.statusCode());
        assertEquals(2, repositorio.eventos.size());
        assertEquals(ResultadoAuditoria.INICIADA, repositorio.eventos.get(0).resultado());
        assertEquals(ResultadoAuditoria.EXITOSA, repositorio.eventos.get(1).resultado());
        assertNullIdentity(repositorio.eventos.get(0));
        assertEquals(repositorio.eventos.get(0).idOperacion(), repositorio.eventos.get(1).idOperacion());
    }

    @Test
    @DisplayName("IA-CE-01: no ejecuta la ruta si falla el inicio de auditoría")
    void fallaInicioCierraRuta() throws Exception {
        ListaAuditoria fallida = new ListaAuditoria() {
            @Override public synchronized void guardar(EventoAuditoria evento) {
                throw new ErrorAuditoriaException("fallo", null);
            }
        };
        app = crearApp(fallida);
        HttpResponse<String> respuesta = enviar("/pacientes/123");

        assertEquals(503, respuesta.statusCode());
        assertTrue(respuesta.body().contains("no se pudo registrar"));
    }

    @Test
    @DisplayName("IA-CE-02: falla del evento final responde incertidumbre explícita")
    void fallaFinalExplicaEstadoPosible() throws Exception {
        ListaAuditoria fallaFinal = new ListaAuditoria() {
            @Override public synchronized void guardar(EventoAuditoria evento) {
                if (eventos.size() == 1) throw new ErrorAuditoriaException("fallo", null);
                eventos.add(evento);
            }
        };
        app = crearApp(fallaFinal);
        HttpResponse<String> respuesta = enviar("/pacientes/123");

        assertEquals(503, respuesta.statusCode());
        assertTrue(respuesta.body().contains("puede haberse aplicado"));
        assertEquals(1, fallaFinal.eventos.size());
    }

    @Test
    @DisplayName("IA-EU-02: registra la realización con recurso y cita identificados")
    void registraRealizacion() throws Exception {
        app = Servidor.crear(appRutas -> appRutas.post("/citas/{idCita}/realizacion",
                        ctx -> ctx.status(201).result("registrado")),
                rutasAuditoria(repositorio)).start(0);
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + app.port()
                        + "/citas/CITA-17/realizacion"))
                .POST(HttpRequest.BodyPublishers.noBody()).build();
        HttpResponse<String> respuesta = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(201, respuesta.statusCode());
        assertEquals("REGISTRAR_REALIZACION_PRUEBA", repositorio.eventos.get(0).accion());
        assertEquals("PRUEBA", repositorio.eventos.get(0).recurso());
        assertEquals("CITA-17", repositorio.eventos.get(0).idRecurso());
        assertEquals(ResultadoAuditoria.EXITOSA, repositorio.eventos.get(1).resultado());
    }

    @Test
    @DisplayName("IA-EU-03: una excepción de la operación queda como ERROR")
    void excepcionSeAuditaComoError() throws Exception {
        Rutas recurso = appRutas -> appRutas.get("/pacientes/{dni}", ctx -> {
            throw new IllegalStateException("detalle interno");
        });
        app = Servidor.crear(recurso, rutasAuditoria(repositorio)).start(0);

        HttpResponse<String> respuesta = enviar("/pacientes/123");

        assertEquals(500, respuesta.statusCode());
        assertEquals(ResultadoAuditoria.ERROR, repositorio.eventos.get(1).resultado());
        assertTrue(repositorio.eventos.get(1).detalle().contains("HTTP 500"));
    }

    private io.javalin.Javalin crearApp(ListaAuditoria repo) {
        ServicioAuditoria servicio = new ServicioAuditoriaImpl(repo,
                new ServicioRolesImpl(new RolRepositorioEnMemoria()));
        Rutas recurso = app -> app.get("/pacientes/{dni}", ctx -> ctx.result("datos"));
        return Servidor.crear(recurso, rutasAuditoria(servicio)).start(0);
    }

    private RutasAuditoria rutasAuditoria(AuditoriaRepositorio repo) {
        ServicioAuditoria servicio = new ServicioAuditoriaImpl(repo,
                new ServicioRolesImpl(new RolRepositorioEnMemoria()));
        return rutasAuditoria(servicio);
    }

    private RutasAuditoria rutasAuditoria(ServicioAuditoria servicio) {
        return new RutasAuditoria(new ControladorAuditoria(servicio), servicio, ctx -> Optional.empty());
    }

    private HttpResponse<String> enviar(String ruta) throws Exception {
        return HttpClient.newHttpClient().send(HttpRequest.newBuilder(
                        URI.create("http://localhost:" + app.port() + ruta)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static void assertNullIdentity(EventoAuditoria evento) {
        assertEquals(null, evento.actor());
        assertEquals(null, evento.rolActor());
    }

    private static class ListaAuditoria implements AuditoriaRepositorio {
        final List<EventoAuditoria> eventos = new ArrayList<>();
        @Override public synchronized void guardar(EventoAuditoria evento) { eventos.add(evento); }
        @Override public synchronized List<EventoAuditoria> buscar(FiltrosAuditoria filtros) { return List.of(); }
        @Override public synchronized long contar(FiltrosAuditoria filtros) { return 0; }
    }
}
