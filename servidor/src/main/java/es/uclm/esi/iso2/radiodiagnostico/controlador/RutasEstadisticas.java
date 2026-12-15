package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.estadisticas.ResultadoEstadisticas;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import java.util.Objects;

public class RutasEstadisticas implements Rutas {

    public static final String RUTA_ESTADISTICAS = "/estadisticas";

    private final ControladorEstadisticas controlador;

    public RutasEstadisticas(ControladorEstadisticas controlador) {
        this.controlador = Objects.requireNonNull(controlador, "El controlador es obligatorio");
    }

    @Override
    public void registrar(Javalin app) {
        app.get(RUTA_ESTADISTICAS, this::getEstadisticas);
    }

    private void getEstadisticas(Context ctx) {
        ResultadoEstadisticas resultado = controlador.getEstadisticas();
        ctx.status(resultado.correcto() ? HttpStatus.OK : HttpStatus.INTERNAL_SERVER_ERROR)
                .json(resultado);
    }
}
