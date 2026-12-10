package es.uclm.esi.iso2.radiodiagnostico.controlador;

import io.javalin.Javalin;
import java.util.Objects;

/**
 * API REST del CdU32 (D-009, D-029).
 *
 * <pre>
 * GET /informes-operativos?desde=aaaa-mm-dd&amp;hasta=aaaa-mm-dd
 *   respuesta: {"correcto","mensaje","informe"} con 200, 400 o 500
 * </pre>
 */
public class RutasInformesOperativos implements Rutas {

    public static final String RUTA = "/informes-operativos";

    private final ControladorInformesOperativos controlador;

    public RutasInformesOperativos(ControladorInformesOperativos controlador) {
        this.controlador = Objects.requireNonNull(controlador, "El controlador es obligatorio");
    }

    @Override
    public void registrar(Javalin app) {
        app.get(RUTA, ctx -> {
            ControladorInformesOperativos.Respuesta respuesta =
                    controlador.generar(ctx.queryParam("desde"), ctx.queryParam("hasta"));
            ctx.status(respuesta.codigo()).json(respuesta.resultado());
        });
    }
}
