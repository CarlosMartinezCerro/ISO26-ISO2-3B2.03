package es.uclm.esi.iso2.radiodiagnostico.auditoria;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doThrow;

import es.uclm.esi.iso2.radiodiagnostico.rol.Permiso;
import es.uclm.esi.iso2.radiodiagnostico.rol.Rol;
import es.uclm.esi.iso2.radiodiagnostico.rol.ServicioRoles;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

@DisplayName("CdU35 · ServicioAuditoriaImpl")
class ServicioAuditoriaImplTest {
    private AuditoriaRepositorio repositorio;
    private ServicioRoles roles;
    private ServicioAuditoriaImpl servicio;

    @BeforeEach void preparar() {
        repositorio = Mockito.mock(AuditoriaRepositorio.class);
        roles = Mockito.mock(ServicioRoles.class);
        servicio = new ServicioAuditoriaImpl(repositorio, roles);
    }

    @Test
    @DisplayName("SA-EU-01: registra un evento sin identidad disponible")
    void registraEventoDesconocido() {
        EventoAuditoria evento = EventoAuditoria.crear("op", java.time.Instant.EPOCH, null,
                "CONSULTAR", "CITA", null, ResultadoAuditoria.INICIADA, "inicio");

        servicio.registrar(evento);

        verify(repositorio).guardar(evento);
    }

    @Test
    @DisplayName("SA-CE-01: propaga el error de persistencia del inicio")
    void errorAlRegistrarSePropaga() {
        EventoAuditoria evento = EventoAuditoria.crear("op", java.time.Instant.EPOCH, null,
                "CONSULTAR", "CITA", null, ResultadoAuditoria.INICIADA, "inicio");
        doThrow(new ErrorAuditoriaException("fallo", null)).when(repositorio).guardar(evento);

        assertThrows(ErrorAuditoriaException.class, () -> servicio.registrar(evento));
    }

    @Test
    @DisplayName("SA-CE-02: consulta con permiso AUDITAR_ACCESOS")
    void consultaAutorizada() {
        ActorAuditoria actor = new ActorAuditoria("admin-1", "ADMINISTRADOR");
        FiltrosAuditoria filtros = new FiltrosAuditoria(null, null, null, null, null, null, 0, 25);
        when(roles.tienePermiso(Rol.ADMINISTRADOR, Permiso.AUDITAR_ACCESOS)).thenReturn(true);
        when(repositorio.consultarPagina(filtros))
                .thenReturn(new PaginaAuditoria(List.of(), 0, filtros.pagina(), filtros.tamanoPagina()));

        PaginaAuditoria pagina = servicio.consultar(filtros, actor);

        assertEquals(0, pagina.total());
        verify(repositorio).consultarPagina(filtros);
    }

    @Test
    @DisplayName("SA-CE-03: deniega identidad sin permiso antes de consultar")
    void deniegaSinPermiso() {
        ActorAuditoria actor = new ActorAuditoria("med-1", "MEDICO");
        FiltrosAuditoria filtros = new FiltrosAuditoria(null, null, null, null, null, null, 0, 25);

        assertThrows(AccesoAuditoriaDenegadoException.class, () -> servicio.consultar(filtros, actor));

        verify(roles).tienePermiso(Rol.MEDICO, Permiso.AUDITAR_ACCESOS);
        verify(repositorio, never()).consultarPagina(filtros);
    }

    @Test
    @DisplayName("SA-CE-04: no consulta cuando no hay identidad")
    void deniegaIdentidadDesconocida() {
        FiltrosAuditoria filtros = new FiltrosAuditoria(null, null, null, null, null, null, 0, 25);
        assertThrows(IdentidadAuditoriaNoDisponibleException.class, () -> servicio.consultar(filtros, null));
        verify(repositorio, never()).consultarPagina(filtros);
    }
}
