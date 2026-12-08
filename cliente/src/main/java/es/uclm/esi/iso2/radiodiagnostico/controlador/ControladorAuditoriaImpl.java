package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.auditoria.ClienteAuditoria;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.ErrorComunicacionAuditoriaException;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.FiltrosAuditoriaCliente;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.PaginaAuditoriaCliente;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.ResultadoConsultaAuditoriaCliente;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaAuditoria;
import java.util.Objects;

/** Coordina consulta y navegación de resultados; el servidor conserva la decisión de autorización. */
public class ControladorAuditoriaImpl implements ControladorAuditoria {
    private static final int TAMANO_PAGINA = 25;
    private final VistaAuditoria vista;
    private final ClienteAuditoria cliente;
    private int paginaActual;
    private long total;

    public ControladorAuditoriaImpl(VistaAuditoria vista, ClienteAuditoria cliente) {
        this.vista = Objects.requireNonNull(vista, "La vista es obligatoria");
        this.cliente = Objects.requireNonNull(cliente, "El cliente es obligatorio");
    }

    @Override public void consultar() {
        paginaActual = 0;
        cargar();
    }

    @Override public void anterior() {
        if (paginaActual > 0) {
            paginaActual--;
            cargar();
        }
    }

    @Override public void siguiente() {
        if (((long) paginaActual + 1) * TAMANO_PAGINA < total) {
            paginaActual++;
            cargar();
        }
    }

    private void cargar() {
        try {
            FiltrosAuditoriaCliente filtros = vista.filtros(paginaActual, TAMANO_PAGINA);
            ResultadoConsultaAuditoriaCliente resultado = cliente.consultar(filtros);
            if (resultado == null || !resultado.correcto() || resultado.pagina() == null) {
                total = 0;
                vista.mostrarError(resultado == null || resultado.mensaje() == null
                        ? "El servidor no devolvió resultados de auditoría." : resultado.mensaje());
                vista.mostrarPagina(null);
                return;
            }
            PaginaAuditoriaCliente pagina = resultado.pagina();
            total = pagina.total();
            paginaActual = pagina.pagina();
            vista.mostrarPagina(pagina);
        } catch (IllegalArgumentException e) {
            vista.mostrarError(e.getMessage());
            vista.mostrarPagina(null);
        } catch (ErrorComunicacionAuditoriaException e) {
            total = 0;
            vista.mostrarError(e.getMessage());
            vista.mostrarPagina(null);
        }
    }
}
