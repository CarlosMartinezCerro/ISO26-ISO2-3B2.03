package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.informe.ResultadoHistorialPruebas;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import java.util.Objects;

/**
 * API REST del CdU10 · Consultar pruebas históricas (D-009).
 *
 * <pre>
 * GET /historial?dniPaciente=12345678Z
 *   respuesta: {"correcto", "mensaje", "pruebas": [...]}
 *              con 200 si la consulta es válida (aunque no haya pruebas) y 400 si se rechaza
 * </pre>
 */
public class RutasHistorialPruebas implements Rutas {

    public static final String RUTA_HISTORIAL = "/historial";
    public static final String PARAMETRO_DNI = "dniPaciente";

    private final ControladorHistorialPruebas controlador;

    public RutasHistorialPruebas(ControladorHistorialPruebas controlador) {
        this.controlador = Objects.requireNonNull(controlador, "El controlador es obligatorio");
    }

    @Override
    public void registrar(Javalin app) {
        app.get(RUTA_HISTORIAL, this::consultar);
    }

    private void consultar(Context ctx) {
        ResultadoHistorialPruebas resultado =
                controlador.consultarPruebasHistoricas(ctx.queryParam(PARAMETRO_DNI));
        ctx.status(resultado.correcto() ? HttpStatus.OK : HttpStatus.BAD_REQUEST).json(resultado);
    }
}
