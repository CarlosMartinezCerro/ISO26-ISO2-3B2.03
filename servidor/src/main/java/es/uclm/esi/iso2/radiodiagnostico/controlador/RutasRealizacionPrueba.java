package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosRealizacionInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosRealizacionPrueba;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCitaNoRealizableException;
import io.javalin.Javalin;
import io.javalin.http.Context;
import java.util.Map;
import java.util.Objects;

public class RutasRealizacionPrueba implements Rutas {
    private final ControladorRealizacionPrueba controlador;

    public RutasRealizacionPrueba(ControladorRealizacionPrueba controlador) {
        this.controlador = Objects.requireNonNull(controlador, "El controlador es obligatorio");
    }

    @Override
    public void registrar(Javalin app) {
        app.get("/citas/{idCita}", ctx -> ejecutar(ctx, false));
        app.post("/citas/{idCita}/realizacion", ctx -> ejecutar(ctx, true));
    }

    private void ejecutar(Context ctx, boolean registrar) {
        DatosRealizacionPrueba datos = null;
        if (registrar) {
            try {
                datos = ctx.bodyAsClass(DatosRealizacionPrueba.class);
            } catch (Exception e) {
                ctx.status(400).json(Map.of("error", "La petición de realización no tiene un formato válido."));
                return;
            }
        }
        try {
            var cita = registrar
                    ? controlador.registrarRealizacion(ctx.pathParam("idCita"), datos)
                    : controlador.buscarCita(ctx.pathParam("idCita"));
            ctx.status(registrar ? 201 : 200).json(cita);
        } catch (CitaNoEncontradaException e) {
            ctx.status(404).json(Map.of("error", e.getMessage()));
        } catch (DatosRealizacionInvalidosException | EstadoCitaNoRealizableException e) {
            ctx.status(400).json(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            ctx.status(500).json(Map.of("error", "No se pudo completar la operación de realización."));
        }
    }
}
