package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.cita.DatosCambioCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoCambioCita;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import java.util.Objects;

public class RutasCambioCitas implements Rutas {

    private static final String PETICION_MAL_FORMADA =
            "La petición de cambio no tiene un formato válido.";
    private final ControladorCambioCitas controlador;

    public RutasCambioCitas(ControladorCambioCitas controlador) {
        this.controlador = Objects.requireNonNull(controlador, "El controlador es obligatorio");
    }

    @Override
    public void registrar(Javalin app) {
        app.post("/citas/{idCita}/cambios", this::solicitarCambio);
    }

    private void solicitarCambio(Context contexto) {
        DatosCambioCita datos;
        try {
            datos = contexto.bodyAsClass(DatosCambioCita.class);
        } catch (Exception e) {
            contexto.status(HttpStatus.BAD_REQUEST)
                    .json(new ResultadoCambioCita(false, PETICION_MAL_FORMADA, null));
            return;
        }

        ResultadoCambioCita resultado = controlador.solicitarCambio(
                contexto.pathParam("idCita"), datos);
        contexto.status(resultado.correcto() ? HttpStatus.CREATED : HttpStatus.BAD_REQUEST)
                .json(resultado);
    }
}
