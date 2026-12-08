package es.uclm.esi.iso2.radiodiagnostico.auditoria;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import es.uclm.esi.iso2.radiodiagnostico.Servidor;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorAuditoria;
import es.uclm.esi.iso2.radiodiagnostico.controlador.Rutas;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasAuditoria;
import es.uclm.esi.iso2.radiodiagnostico.rol.RolRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.rol.ServicioRolesImpl;
import io.javalin.Javalin;
import java.lang.reflect.Constructor;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

/** Integración con los registradores reales: cada fila comprueba un endpoint registrado por el servidor. */
class MatrizRutasAuditoriaCdU35Test {
    private static Javalin app;
    private static final MemoriaAuditoria REPOSITORIO = new MemoriaAuditoria();
    private static final String[] REGISTRADORES = {
            "RutasAgendaMedico", "RutasCambioCitas", "RutasCancelacionCitas",
            "RutasCancelacionCitasPaciente", "RutasCitas", "RutasConfirmacionCitas",
            "RutasConsultaEstado", "RutasConsultaSeguimientos", "RutasEncuestas",
            "RutasGestionPrioridades", "RutasGestionSolicitudes", "RutasHistorialPruebas",
            "RutasImagenes", "RutasIncidencias", "RutasInforme", "RutasListaEspera",
            "RutasModificacionPacientes", "RutasNotificaciones", "RutasNotificacionInforme",
            "RutasPacientes", "RutasReprogramacionCitas", "RutasRealizacionPrueba",
            "RutasRoles", "RutasSolicitudes", "RutasSolicitudSeguimiento"
    };

    @BeforeAll static void iniciar() throws Exception {
        List<Rutas> rutas = new ArrayList<>();
        String paquete = "es.uclm.esi.iso2.radiodiagnostico.controlador.";
        for (String nombre : REGISTRADORES) {
            Class<?> tipo = Class.forName(paquete + nombre);
            Constructor<?> constructor = tipo.getConstructors()[0];
            rutas.add((Rutas) constructor.newInstance(mock(constructor.getParameterTypes()[0])));
        }
        ServicioAuditoria servicio = new ServicioAuditoriaImpl(REPOSITORIO,
                new ServicioRolesImpl(new RolRepositorioEnMemoria()));
        rutas.add(new RutasAuditoria(new ControladorAuditoria(servicio), servicio, ctx -> Optional.empty()));
        rutas.add(route -> route.get("/health", ctx -> ctx.result("ok")));
        app = Servidor.crear(rutas.toArray(Rutas[]::new)).start(0);
    }

    @AfterAll static void detener() { if (app != null) app.stop(); }
    @BeforeEach void limpiar() { REPOSITORIO.limpiar(); }

    @ParameterizedTest(name = "{0}: {1} {2}")
    @CsvFileSource(resources = "/cdu35/matriz-rutas-auditoria.csv", numLinesToSkip = 1)
    void rutaRegistraInicioResultadoYClasificacion(String id, String registrador, String metodo, String ruta,
                                                   String accion, String recurso, String idRecurso) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://localhost:" + app.port() + ruta));
        if (metodo.equals("GET")) builder.GET();
        else if (metodo.equals("DELETE")) builder.DELETE();
        else builder.header("Content-Type", "application/json")
                    .method(metodo, HttpRequest.BodyPublishers.ofString("{\"diagnostico\":\"SENTINEL-CLINICO\"}"));

        HttpResponse<String> respuesta = HttpClient.newHttpClient().send(builder.build(),
                HttpResponse.BodyHandlers.ofString());

        List<EventoAuditoria> eventos = REPOSITORIO.eventos();
        assertEquals(2, eventos.size(), id + " debe crear exactamente dos eventos");
        EventoAuditoria inicio = eventos.get(0);
        EventoAuditoria fin = eventos.get(1);
        assertEquals(ResultadoAuditoria.INICIADA, inicio.resultado(), id);
        assertEquals(accion, inicio.accion(), id);
        assertEquals(recurso, inicio.recurso(), id);
        assertEquals("-".equals(idRecurso) ? null : idRecurso, inicio.idRecurso(), id);
        assertEquals(inicio.idOperacion(), fin.idOperacion(), id);
        assertEquals(accion, fin.accion(), id);
        assertEquals(recurso, fin.recurso(), id);
        assertEquals("-".equals(idRecurso) ? null : idRecurso, fin.idRecurso(), id);
        ResultadoAuditoria esperado = respuesta.statusCode() < 400 ? ResultadoAuditoria.EXITOSA
                : respuesta.statusCode() < 500 ? ResultadoAuditoria.RECHAZADA : ResultadoAuditoria.ERROR;
        assertEquals(esperado, fin.resultado(), id + " HTTP " + respuesta.statusCode());
        assertFalse((inicio.detalle() + fin.detalle()).contains("SENTINEL-CLINICO"), id);
        assertTrue(inicio.actor() == null && fin.actor() == null, id + " registra identidad desconocida");
    }

    @org.junit.jupiter.api.Test
    void rutaDeSaludNoGeneraEventos() throws Exception {
        HttpResponse<String> respuesta = HttpClient.newHttpClient().send(HttpRequest.newBuilder(
                        URI.create("http://localhost:" + app.port() + "/health")).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, respuesta.statusCode());
        assertTrue(REPOSITORIO.eventos().isEmpty());
    }

    private static final class MemoriaAuditoria implements AuditoriaRepositorio {
        private final List<EventoAuditoria> elementos = new ArrayList<>();
        synchronized void limpiar() { elementos.clear(); }
        synchronized List<EventoAuditoria> eventos() { return List.copyOf(elementos); }
        @Override public synchronized void guardar(EventoAuditoria evento) { elementos.add(evento); }
        @Override public synchronized List<EventoAuditoria> buscar(FiltrosAuditoria filtros) { return List.of(); }
        @Override public synchronized long contar(FiltrosAuditoria filtros) { return 0; }
    }
}
