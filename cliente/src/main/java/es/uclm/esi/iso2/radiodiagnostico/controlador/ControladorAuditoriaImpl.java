package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.auditoria.ClienteAuditoria;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.ErrorComunicacionAuditoriaException;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.FiltrosAuditoriaCliente;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.PaginaAuditoriaCliente;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.ResultadoConsultaAuditoriaCliente;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaAuditoria;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Consumer;
import javafx.application.Platform;

/** Coordinates asynchronous queries and pagination; the server remains the authorization boundary. */
public class ControladorAuditoriaImpl implements ControladorAuditoria {
    private static final int TAMANO_PAGINA = 25;
    private final VistaAuditoria vista;
    private final ClienteAuditoria cliente;
    private final Consumer<Runnable> despachoUi;
    private int paginaActual;
    private long total;
    private boolean cargando;

    public ControladorAuditoriaImpl(VistaAuditoria vista, ClienteAuditoria cliente) {
        this(vista, cliente, Platform::runLater);
    }

    ControladorAuditoriaImpl(VistaAuditoria vista, ClienteAuditoria cliente, Consumer<Runnable> despachoUi) {
        this.vista = Objects.requireNonNull(vista, "La vista es obligatoria");
        this.cliente = Objects.requireNonNull(cliente, "El cliente es obligatorio");
        this.despachoUi = Objects.requireNonNull(despachoUi, "El despacho UI es obligatorio");
    }

    @Override public void consultar() {
        if (cargando) return;
        paginaActual = 0;
        cargar();
    }

    @Override public void anterior() {
        if (!cargando && paginaActual > 0) {
            paginaActual--;
            cargar();
        }
    }

    @Override public void siguiente() {
        if (!cargando && ((long) paginaActual + 1) * TAMANO_PAGINA < total) {
            paginaActual++;
            cargar();
        }
    }

    private void cargar() {
        if (cargando) return;
        final FiltrosAuditoriaCliente filtros;
        try {
            filtros = vista.filtros(paginaActual, TAMANO_PAGINA);
        } catch (IllegalArgumentException e) {
            limpiarYMostrarError(e.getMessage());
            return;
        }
        cargando = true;
        vista.mostrarCargando(true);
        try {
            CompletableFuture<ResultadoConsultaAuditoriaCliente> peticion = cliente.consultar(filtros);
            if (peticion == null) {
                throw new ErrorComunicacionAuditoriaException("El cliente no inicio la consulta.", null);
            }
            peticion.whenComplete((resultado, fallo) -> despachoUi.accept(() -> completar(resultado, fallo)));
        } catch (RuntimeException e) {
            completar(null, e);
        }
    }

    private void completar(ResultadoConsultaAuditoriaCliente resultado, Throwable fallo) {
        cargando = false;
        vista.mostrarCargando(false);
        if (fallo != null) {
            Throwable causa = desenvolver(fallo);
            String mensaje = causa instanceof ErrorComunicacionAuditoriaException
                    ? causa.getMessage() : "No se pudo consultar la auditoria.";
            limpiarYMostrarError(mensaje);
            return;
        }
        if (resultado == null || !resultado.correcto() || resultado.pagina() == null) {
            String mensaje = resultado == null || resultado.mensaje() == null
                    ? "El servidor no devolvio resultados de auditoria." : resultado.mensaje();
            limpiarYMostrarError(mensaje);
            return;
        }
        PaginaAuditoriaCliente pagina = resultado.pagina();
        total = pagina.total();
        paginaActual = pagina.pagina();
        vista.mostrarPagina(pagina);
    }

    private void limpiarYMostrarError(String mensaje) {
        total = 0;
        paginaActual = 0;
        vista.mostrarPagina(null);
        vista.mostrarError(mensaje == null ? "No se pudo consultar la auditoria." : mensaje);
    }

    private static Throwable desenvolver(Throwable error) {
        Throwable causa = error;
        while ((causa instanceof CompletionException || causa instanceof java.util.concurrent.ExecutionException)
                && causa.getCause() != null) {
            causa = causa.getCause();
        }
        return causa;
    }
}