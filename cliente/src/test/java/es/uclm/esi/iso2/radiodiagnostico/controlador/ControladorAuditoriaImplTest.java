package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import es.uclm.esi.iso2.radiodiagnostico.auditoria.ClienteAuditoria;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.ErrorComunicacionAuditoriaException;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.FiltrosAuditoriaCliente;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.PaginaAuditoriaCliente;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.ResultadoConsultaAuditoriaCliente;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaAuditoria;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("CdU35 · ControladorAuditoriaImpl")
class ControladorAuditoriaImplTest {
    @Test
    @DisplayName("CA-EU-01: reinicia filtros y navega páginas según el total")
    void navegaPaginacion() {
        VistaFalsa vista = new VistaFalsa();
        List<FiltrosAuditoriaCliente> recibidos = new ArrayList<>();
        ClienteAuditoria cliente = filtros -> {
            recibidos.add(filtros);
            return new ResultadoConsultaAuditoriaCliente(true, "ok",
                    new PaginaAuditoriaCliente(List.of(), 26, filtros.pagina(), filtros.tamanoPagina()));
        };
        ControladorAuditoriaImpl controlador = new ControladorAuditoriaImpl(vista, cliente);

        controlador.consultar();
        controlador.siguiente();
        controlador.siguiente();
        controlador.anterior();

        assertEquals(List.of(0, 1, 0), recibidos.stream().map(FiltrosAuditoriaCliente::pagina).toList());
        assertEquals(0, vista.pagina.pagina());
        assertEquals(0, vista.errores.size());
    }

    @Test
    @DisplayName("CA-CE-01: no muestra una respuesta de error como datos recientes")
    void error401LimpiaPagina() {
        VistaFalsa vista = new VistaFalsa();
        ClienteAuditoria cliente = filtros -> new ResultadoConsultaAuditoriaCliente(false,
                "Se requiere identidad", null);
        ControladorAuditoriaImpl controlador = new ControladorAuditoriaImpl(vista, cliente);

        controlador.consultar();

        assertEquals("Se requiere identidad", vista.errores.getFirst());
        assertNull(vista.pagina);
    }

    @Test
    @DisplayName("CA-CE-02: error de transporte queda visible y limpia la página")
    void errorTransporte() {
        VistaFalsa vista = new VistaFalsa();
        ClienteAuditoria cliente = filtros -> { throw new ErrorComunicacionAuditoriaException("offline", null); };
        new ControladorAuditoriaImpl(vista, cliente).consultar();

        assertEquals("offline", vista.errores.getFirst());
        assertNull(vista.pagina);
    }

    private static final class VistaFalsa implements VistaAuditoria {
        final List<String> errores = new ArrayList<>();
        PaginaAuditoriaCliente pagina;
        @Override public FiltrosAuditoriaCliente filtros(int page, int size) {
            return new FiltrosAuditoriaCliente(null, null, null, null, null, null, page, size);
        }
        @Override public void mostrarPagina(PaginaAuditoriaCliente page) { pagina = page; }
        @Override public void mostrarError(String error) { errores.add(error); }
        @Override public void alPulsarConsultar(Runnable accion) { }
        @Override public void alPulsarAnterior(Runnable accion) { }
        @Override public void alPulsarSiguiente(Runnable accion) { }
    }
}
