package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.ClienteGestionSolicitudes;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaGestionarSolicitudes;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.ForkJoinPool;
import java.util.function.Consumer;

public class ControladorGestionarSolicitudesImpl implements ControladorGestionarSolicitudes {
    private final VistaGestionarSolicitudes vista;
    private final ClienteGestionSolicitudes cliente;
    private final Executor ejecutor;
    private final Consumer<Runnable> publicarEnVista;
    private boolean cancelando;

    public ControladorGestionarSolicitudesImpl(VistaGestionarSolicitudes vista,
            ClienteGestionSolicitudes cliente) {
        this(vista, cliente, ForkJoinPool.commonPool(), javafx.application.Platform::runLater);
    }

    public ControladorGestionarSolicitudesImpl(VistaGestionarSolicitudes vista,
            ClienteGestionSolicitudes cliente, Executor ejecutor, Consumer<Runnable> publicarEnVista) {
        this.vista = Objects.requireNonNull(vista);
        this.cliente = Objects.requireNonNull(cliente);
        this.ejecutor = Objects.requireNonNull(ejecutor);
        this.publicarEnVista = Objects.requireNonNull(publicarEnVista);
    }

    @Override
    public void cancelarSolicitud(String dniMedico, String idSolicitud, String estado) {
        if (!"PENDIENTE".equals(estado)) {
            vista.mostrarError("Solo se pueden cancelar solicitudes pendientes.");
            return;
        }
        ejecutar("¿Desea cancelar la solicitud " + idSolicitud + "?",
                () -> cliente.cancelarSolicitud(dniMedico, idSolicitud));
    }

    @Override
    public void cancelarRepeticionSeguimiento(String dniMedico, String idSeguimiento,
            String idRepeticion, String estado) {
        // CdU14 presenta PENDIENTE_CITA como PENDIENTE; el servidor valida el estado real.
        if (!"PENDIENTE_CITA".equals(estado) && !"PENDIENTE".equals(estado)) {
            vista.mostrarError("Solo se pueden cancelar repeticiones pendientes de cita.");
            return;
        }
        ejecutar("¿Desea cancelar la repetición " + idRepeticion + "?",
                () -> cliente.cancelarRepeticionSeguimiento(dniMedico, idSeguimiento, idRepeticion));
    }

    private void ejecutar(String confirmacion, java.util.function.Supplier<
            es.uclm.esi.iso2.radiodiagnostico.solicitud.ResultadoGestionSolicitudes> operacion) {
        if (cancelando || !vista.confirmarCancelacion(confirmacion)) {
            return;
        }
        cancelando = true;
        vista.establecerCancelacionEnCurso(true);
        ejecutor.execute(() -> {
            try {
                var resultado = operacion.get();
                publicarEnVista.accept(() -> {
                    vista.mostrarResultado(resultado.mensaje());
                    vista.actualizarSolicitudes();
                    finalizar();
                });
            } catch (ErrorComunicacionException e) {
                publicarEnVista.accept(() -> {
                    vista.mostrarError(e.getMessage());
                    finalizar();
                });
            }
        });
    }

    private void finalizar() {
        cancelando = false;
        vista.establecerCancelacionEnCurso(false);
    }
}
