package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.prueba.UsuarioNoMedicoException;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.DatosGestionSolicitudesInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.EstadoSolicitudNoCancelableException;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.RepeticionNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ResultadoGestionSolicitudes;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudAjenaException;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudNoEncontradaException;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import java.util.Objects;

public class RutasGestionSolicitudes implements Rutas {
    public static final String RUTA_SOLICITUD =
            "/medicos/{dniMedico}/solicitudes/{idSolicitud}/cancelacion";
    public static final String RUTA_REPETICION =
            "/medicos/{dniMedico}/seguimientos/{idSeguimiento}/repeticiones/{idRepeticion}/cancelacion";
    private final ControladorGestionSolicitudes controlador;

    public RutasGestionSolicitudes(ControladorGestionSolicitudes controlador) {
        this.controlador = Objects.requireNonNull(controlador);
    }

    @Override
    public void registrar(Javalin app) {
        app.post(RUTA_SOLICITUD, this::cancelarSolicitud);
        app.post(RUTA_REPETICION, this::cancelarRepeticion);
    }

    private void cancelarSolicitud(Context ctx) {
        ejecutar(ctx, () -> controlador.cancelarSolicitud(ctx.pathParam("dniMedico"),
                ctx.pathParam("idSolicitud")), "Solicitud cancelada correctamente.");
    }

    private void cancelarRepeticion(Context ctx) {
        ejecutar(ctx, () -> controlador.cancelarRepeticionSeguimiento(
                ctx.pathParam("dniMedico"), ctx.pathParam("idSeguimiento"),
                ctx.pathParam("idRepeticion")), "Repetición cancelada correctamente.");
    }

    private static void ejecutar(Context ctx, Runnable operacion, String mensajeExito) {
        try {
            operacion.run();
            ctx.status(HttpStatus.OK).json(new ResultadoGestionSolicitudes(true, mensajeExito));
        } catch (DatosGestionSolicitudesInvalidosException e) {
            responder(ctx, HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (UsuarioNoMedicoException | SolicitudAjenaException e) {
            responder(ctx, HttpStatus.FORBIDDEN, e.getMessage());
        } catch (SolicitudNoEncontradaException | RepeticionNoEncontradaException e) {
            responder(ctx, HttpStatus.NOT_FOUND, e.getMessage());
        } catch (EstadoSolicitudNoCancelableException e) {
            responder(ctx, HttpStatus.CONFLICT, e.getMessage());
        } catch (RuntimeException e) {
            responder(ctx, HttpStatus.INTERNAL_SERVER_ERROR,
                    "No se pudo completar la cancelación.");
        }
    }

    private static void responder(Context ctx, HttpStatus status, String mensaje) {
        ctx.status(status).json(new ResultadoGestionSolicitudes(false, mensaje));
    }
}
