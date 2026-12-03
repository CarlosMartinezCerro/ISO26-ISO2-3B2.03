package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.Servidor;
import es.uclm.esi.iso2.radiodiagnostico.prueba.RegistroMedicosSimulado;
import es.uclm.esi.iso2.radiodiagnostico.prueba.RepeticionSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.SolicitudSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.SolicitudSeguimientoRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.prueba.EstadoRepeticionSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.PeriodicidadSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.UnidadPeriodicidad;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ServicioGestionSolicitudesImpl;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudPrueba;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudRepositorioEnMemoria;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Set;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

class RutasGestionSolicitudesCdU15Test {
    private static final String MEDICO = "00000001R";

    @Test
    @DisplayName("RT-EU-01")
    void respondeOkYActualizaElEstadoEnCancelacionValida() throws Exception {
        SolicitudRepositorioEnMemoria solicitudes = new SolicitudRepositorioEnMemoria();
        solicitudes.guardar(new SolicitudPrueba("SOL-1", "12345678A", MEDICO, "TAC",
                PrioridadSolicitud.URGENTE, EstadoSolicitud.PENDIENTE));
        var app = app(solicitudes, new SolicitudSeguimientoRepositorioEnMemoria());
        app.start(0);
        try {
            HttpResponse<String> respuesta = post(app, "/medicos/" + MEDICO
                    + "/solicitudes/SOL-1/cancelacion");
            assertEquals(200, respuesta.statusCode());
            assertTrue(respuesta.body().contains("correctamente"));
            assertEquals(EstadoSolicitud.CANCELADA,
                    solicitudes.buscarPorId("SOL-1").orElseThrow().estado());
        } finally {
            app.stop();
        }
    }

    @Test
    @DisplayName("RT-CE-01")
    void traduceMedicoInvalidoRecursoAusentePropiedadYConflicto() throws Exception {
        SolicitudRepositorioEnMemoria solicitudes = new SolicitudRepositorioEnMemoria();
        solicitudes.guardar(new SolicitudPrueba("SOL-1", "P-1", MEDICO, "TAC",
                PrioridadSolicitud.URGENTE, EstadoSolicitud.CITADA));
        solicitudes.guardar(new SolicitudPrueba("SOL-2", "P-2", "00000002W", "TAC",
                PrioridadSolicitud.URGENTE, EstadoSolicitud.PENDIENTE));
        var app = app(solicitudes, new SolicitudSeguimientoRepositorioEnMemoria());
        app.start(0);
        try {
            assertEquals(403, post(app, "/medicos/00000009X/solicitudes/SOL-1/cancelacion").statusCode());
            assertEquals(404, post(app, "/medicos/" + MEDICO + "/solicitudes/NO/cancelacion").statusCode());
            assertEquals(403, post(app, "/medicos/" + MEDICO + "/solicitudes/SOL-2/cancelacion").statusCode());
            assertEquals(409, post(app, "/medicos/" + MEDICO + "/solicitudes/SOL-1/cancelacion").statusCode());
            assertEquals(400, post(app, "/medicos/" + MEDICO + "/solicitudes/%20/cancelacion").statusCode());
        } finally {
            app.stop();
        }
    }

    @Test
    @DisplayName("RT-EU-02")
    void cancelaUnaRepeticionPorSuRutaYConservaLaOtra() throws Exception {
        var seguimientos = new SolicitudSeguimientoRepositorioEnMemoria();
        seguimientos.guardar(new SolicitudSeguimiento("SEG-1", "P-1", MEDICO, "TAC", "i", "j",
                PrioridadSolicitud.URGENTE, new PeriodicidadSeguimiento(1, UnidadPeriodicidad.MESES),
                LocalDate.of(2026, 12, 4), 2, null, List.of(
                        new RepeticionSeguimiento("SEG-1-1", "SEG-1", 1, LocalDate.of(2026, 12, 4),
                                EstadoRepeticionSeguimiento.PENDIENTE_CITA),
                        new RepeticionSeguimiento("SEG-1-2", "SEG-1", 2, LocalDate.of(2027, 1, 4),
                                EstadoRepeticionSeguimiento.PENDIENTE_CITA))));
        var app = app(new SolicitudRepositorioEnMemoria(), seguimientos);
        app.start(0);
        try {
            HttpResponse<String> respuesta = post(app, "/medicos/" + MEDICO
                    + "/seguimientos/SEG-1/repeticiones/SEG-1-1/cancelacion");
            assertEquals(200, respuesta.statusCode());
            assertEquals(EstadoRepeticionSeguimiento.CANCELADA,
                    seguimientos.buscarPorId("SEG-1").orElseThrow().repeticiones().getFirst().estado());
            assertEquals(EstadoRepeticionSeguimiento.PENDIENTE_CITA,
                    seguimientos.buscarPorId("SEG-1").orElseThrow().repeticiones().get(1).estado());
        } finally {
            app.stop();
        }
    }

    @Test
    @DisplayName("RT-EG-01")
    void respondeErrorInternoSiFallaLaPersistencia() throws Exception {
        SolicitudRepositorioEnMemoria repo = new SolicitudRepositorioEnMemoria() {
            @Override public synchronized boolean cancelarPendiente(String id, String dniMedico) {
                throw new IllegalStateException("detalle interno");
            }
        };
        repo.guardar(new SolicitudPrueba("SOL-1", "P-1", MEDICO, "TAC",
                PrioridadSolicitud.URGENTE, EstadoSolicitud.PENDIENTE));
        var app = app(repo, new SolicitudSeguimientoRepositorioEnMemoria());
        app.start(0);
        try {
            HttpResponse<String> respuesta = post(app,
                    "/medicos/" + MEDICO + "/solicitudes/SOL-1/cancelacion");
            assertEquals(500, respuesta.statusCode());
            assertTrue(respuesta.body().contains("No se pudo completar"));
            assertFalse(respuesta.body().contains("detalle interno"));
        } finally {
            app.stop();
        }
    }

    private static io.javalin.Javalin app(SolicitudRepositorioEnMemoria solicitudes,
            SolicitudSeguimientoRepositorioEnMemoria seguimientos) {
        return Servidor.crear(new RutasGestionSolicitudes(new ControladorGestionSolicitudes(
                new ServicioGestionSolicitudesImpl(solicitudes, seguimientos,
                        new RegistroMedicosSimulado(Set.of(MEDICO, "00000002W"))))));
    }

    @Test
    @DisplayName("RT-EG-02")
    void controladorRequiereServicio() {
        org.junit.jupiter.api.Assertions.assertThrows(NullPointerException.class,
                () -> new ControladorGestionSolicitudes(null));
    }

    private static HttpResponse<String> post(io.javalin.Javalin app, String path) throws Exception {
        return HttpClient.newHttpClient().send(HttpRequest.newBuilder(
                URI.create("http://localhost:" + app.port() + path))
                .POST(HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString());
    }
}
