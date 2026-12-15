package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.estadisticas.ResultadoEstadisticasMedico;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Objects;

/**
 * Ruta REST del CdU21 (D-009): {@code GET /medicos/{dniMedico}/estadisticas?desde=AAAA-MM-DD&hasta=AAAA-MM-DD}.
 * Las dos fechas son opcionales. Responde 200 con las estadísticas y 400 si se rechaza la consulta.
 */
public class RutasEstadisticasMedico implements Rutas {

    public static final String RUTA = "/medicos/{dniMedico}/estadisticas";
    static final String FECHA_NO_VALIDA = "Las fechas deben tener el formato AAAA-MM-DD.";

    private final ControladorEstadisticasMedico controlador;

    public RutasEstadisticasMedico(ControladorEstadisticasMedico controlador) {
        this.controlador = Objects.requireNonNull(controlador, "El controlador es obligatorio");
    }

    @Override
    public void registrar(Javalin app) {
        app.get(RUTA, this::consultar);
    }

    private void consultar(Context ctx) {
        LocalDate desde;
        LocalDate hasta;
        try {
            desde = fecha(ctx.queryParam("desde"));
            hasta = fecha(ctx.queryParam("hasta"));
        } catch (DateTimeParseException e) {
            ctx.status(HttpStatus.BAD_REQUEST).json(new ResultadoEstadisticasMedico(false, FECHA_NO_VALIDA, null));
            return;
        }
        ResultadoEstadisticasMedico resultado = controlador.consultar(ctx.pathParam("dniMedico"), desde, hasta);
        ctx.status(resultado.correcto() ? HttpStatus.OK : HttpStatus.BAD_REQUEST).json(resultado);
    }

    /** Parámetro ausente o vacío = sin límite. */
    static LocalDate fecha(String texto) {
        return texto == null || texto.isBlank() ? null : LocalDate.parse(texto.trim());
    }
}
