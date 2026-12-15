package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.auditoria.ClienteAuditoria;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.ErrorComunicacionAuditoriaException;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.FiltrosAuditoriaCliente;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.PaginaAuditoriaCliente;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.ResultadoConsultaAuditoriaCliente;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaAuditoria;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("CdU35 - ControladorAuditoriaImpl")
class ControladorAuditoriaImplTest {
    @Test
    @DisplayName("CA-EU-01: reinicia filtros y navega paginas segun el total")
    void navegaPaginacion() {
        VistaFalsa vista = new VistaFalsa();
        List<FiltrosAuditoriaCliente> recibidos = new ArrayList<>();
        ClienteAuditoria cliente = filtros -> {
            recibidos.add(filtros);
            return CompletableFuture.completedFuture(new ResultadoConsultaAuditoriaCliente(true, "ok",
                    new PaginaAuditoriaCliente(List.of(), 26, filtros.pagina(), filtros.tamanoPagina())));
        };
        ControladorAuditoriaImpl controlador = new ControladorAuditoriaImpl(vista, cliente, Runnable::run);

        controlador.consultar();
        controlador.siguiente();
        controlador.siguiente();
        controlador.anterior();

        assertEquals(List.of(0, 1, 0), recibidos.stream().map(FiltrosAuditoriaCliente::pagina).toList());
        assertEquals(0, vista.pagina.pagina());
        assertEquals(0, vista.errores.size());
        assertFalse(vista.cargando);
    }

    @Test
    @DisplayName("CA-EU-02: peticion pendiente no bloquea y se actualiza al despachar en hilo UI")
    void peticionAsincronaNoBloqueaNiDuplica() {
        VistaFalsa vista = new VistaFalsa();
        CompletableFuture<ResultadoConsultaAuditoriaCliente> respuesta = new CompletableFuture<>();
        int[] llamadas = {0};
        List<Runnable> colaUi = new ArrayList<>();
        ClienteAuditoria cliente = filtros -> { llamadas[0]++; return respuesta; };
        ControladorAuditoriaImpl controlador = new ControladorAuditoriaImpl(vista, cliente, colaUi::add);

        controlador.consultar();
        controlador.consultar();

        assertTrue(vista.cargando);
        assertEquals(1, llamadas[0]);
        assertNull(vista.pagina);
        respuesta.complete(new ResultadoConsultaAuditoriaCliente(true, "ok",
                new PaginaAuditoriaCliente(List.of(), 0, 0, 25)));
        assertEquals(1, colaUi.size());
        assertTrue(vista.cargando);

        colaUi.getFirst().run();

        assertFalse(vista.cargando);
        assertEquals(0, vista.pagina.total());
    }

    @Test
    @DisplayName("CA-CE-01: no muestra un rechazo de autorizacion como datos recientes")
    void error401LimpiaPagina() {
        VistaFalsa vista = new VistaFalsa();
        ClienteAuditoria cliente = filtros -> CompletableFuture.completedFuture(
                new ResultadoConsultaAuditoriaCliente(false, "Se requiere identidad", null));
        ControladorAuditoriaImpl controlador = new ControladorAuditoriaImpl(vista, cliente, Runnable::run);

        controlador.consultar();

        assertEquals("Se requiere identidad", vista.errores.getFirst());
        assertNull(vista.pagina);
    }

    @Test
    @DisplayName("CA-CE-02: fallo de transporte queda visible y limpia la pagina")
    void errorTransporte() {
        VistaFalsa vista = new VistaFalsa();
        ClienteAuditoria cliente = filtros -> CompletableFuture.failedFuture(
                new ErrorComunicacionAuditoriaException("offline", null));
        new ControladorAuditoriaImpl(vista, cliente, Runnable::run).consultar();

        assertEquals("offline", vista.errores.getFirst());
        assertNull(vista.pagina);
        assertFalse(vista.cargando);
    }

    @Test
    @DisplayName("CA-CE-03: respuesta ausente se rechaza y limpia la pagina")
    void respuestaNula() {
        VistaFalsa vista = new VistaFalsa();
        ClienteAuditoria cliente = filtros -> CompletableFuture.completedFuture(null);
        new ControladorAuditoriaImpl(vista, cliente, Runnable::run).consultar();

        assertEquals("El servidor no devolvio resultados de auditoria.", vista.errores.getFirst());
        assertNull(vista.pagina);
    }

    private static final class VistaFalsa implements VistaAuditoria {
        final List<String> errores = new ArrayList<>();
        PaginaAuditoriaCliente pagina;
        boolean cargando;
        @Override public FiltrosAuditoriaCliente filtros(int page, int size) {
            return new FiltrosAuditoriaCliente(null, null, null, null, null, null, page, size);
        }
        @Override public void mostrarPagina(PaginaAuditoriaCliente page) { pagina = page; }
        @Override public void mostrarError(String error) { errores.add(error); }
        @Override public void mostrarCargando(boolean estado) { cargando = estado; }
        @Override public void alPulsarConsultar(Runnable accion) { }
        @Override public void alPulsarAnterior(Runnable accion) { }
        @Override public void alPulsarSiguiente(Runnable accion) { }
    }
}