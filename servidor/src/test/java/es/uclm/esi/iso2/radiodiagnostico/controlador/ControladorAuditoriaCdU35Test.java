package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import es.uclm.esi.iso2.radiodiagnostico.auditoria.AccesoAuditoriaDenegadoException;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.ActorAuditoria;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.ErrorAuditoriaException;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.FiltrosAuditoria;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.IdentidadAuditoriaNoDisponibleException;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.PaginaAuditoria;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.ResultadoConsultaAuditoria;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.ServicioAuditoria;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("CdU35 · ControladorAuditoria")
class ControladorAuditoriaCdU35Test {
    private ServicioAuditoria servicio;
    private ControladorAuditoria controlador;
    private final FiltrosAuditoria filtros = new FiltrosAuditoria(null, null, null, null, null, null, 0, 25);
    private final ActorAuditoria actor = new ActorAuditoria("admin-1", "ADMINISTRADOR");

    @BeforeEach void preparar() {
        servicio = mock(ServicioAuditoria.class);
        controlador = new ControladorAuditoria(servicio);
    }

    @Test
    @DisplayName("CA-EU-01: traduce una consulta correcta a HTTP 200")
    void consultaCorrecta() {
        PaginaAuditoria pagina = new PaginaAuditoria(List.of(), 0, 0, 25);
        when(servicio.consultar(filtros, actor)).thenReturn(pagina);

        ControladorAuditoria.Respuesta respuesta = controlador.consultar(filtros, actor);

        assertEquals(200, respuesta.codigo());
        ResultadoConsultaAuditoria cuerpo = (ResultadoConsultaAuditoria) respuesta.cuerpo();
        assertTrue(cuerpo.correcto());
        assertEquals(pagina, cuerpo.pagina());
    }

    @Test
    @DisplayName("CA-CE-01: identidad ausente se traduce a HTTP 401")
    void identidadAusente() {
        when(servicio.consultar(filtros, null)).thenThrow(new IdentidadAuditoriaNoDisponibleException());

        ControladorAuditoria.Respuesta respuesta = controlador.consultar(filtros, null);

        assertError(respuesta, 401, "identidad autenticada");
    }

    @Test
    @DisplayName("CA-CE-02: falta de permiso se traduce a HTTP 403")
    void permisoAusente() {
        when(servicio.consultar(filtros, actor)).thenThrow(new AccesoAuditoriaDenegadoException());

        ControladorAuditoria.Respuesta respuesta = controlador.consultar(filtros, actor);

        assertError(respuesta, 403, "no tiene permiso");
    }

    @Test
    @DisplayName("CA-CE-03: filtro inválido se traduce a HTTP 400")
    void filtroInvalido() {
        when(servicio.consultar(filtros, actor)).thenThrow(new IllegalArgumentException("fecha inválida"));

        ControladorAuditoria.Respuesta respuesta = controlador.consultar(filtros, actor);

        assertError(respuesta, 400, "fecha inválida");
    }

    @Test
    @DisplayName("CA-CE-04: persistencia no disponible se traduce a HTTP 503 sin detalle interno")
    void persistenciaNoDisponible() {
        when(servicio.consultar(filtros, actor)).thenThrow(new ErrorAuditoriaException("detalle sql", null));

        ControladorAuditoria.Respuesta respuesta = controlador.consultar(filtros, actor);

        assertError(respuesta, 503, "Inténtelo más tarde");
        assertFalse(((ResultadoConsultaAuditoria) respuesta.cuerpo()).mensaje().contains("detalle sql"));
    }

    @Test
    @DisplayName("CA-CE-05: error inesperado se traduce a HTTP 500 sin detalle interno")
    void errorInesperado() {
        when(servicio.consultar(filtros, actor)).thenThrow(new IllegalStateException("detalle interno"));

        ControladorAuditoria.Respuesta respuesta = controlador.consultar(filtros, actor);

        assertError(respuesta, 500, "error interno");
        assertFalse(((ResultadoConsultaAuditoria) respuesta.cuerpo()).mensaje().contains("detalle interno"));
    }

    @Test
    @DisplayName("CA-CE-06: no se construye el controlador sin servicio")
    void servicioNulo() {
        assertThrows(NullPointerException.class, () -> new ControladorAuditoria(null));
    }

    private void assertError(ControladorAuditoria.Respuesta respuesta, int codigo, String mensaje) {
        assertEquals(codigo, respuesta.codigo());
        ResultadoConsultaAuditoria cuerpo = (ResultadoConsultaAuditoria) respuesta.cuerpo();
        assertFalse(cuerpo.correcto());
        assertTrue(cuerpo.mensaje().toLowerCase().contains(mensaje.toLowerCase()));
        assertNull(cuerpo.pagina());
    }
}
