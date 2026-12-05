package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.paciente.DatosModificacionPaciente;
import es.uclm.esi.iso2.radiodiagnostico.paciente.ResultadoPaciente;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import java.util.Objects;

/**
 * Rutas REST del CdU23 (D-009):
 * <ul>
 *   <li>{@code GET /pacientes/{dni}}: 200 con el paciente, 404 si no existe, 400 en otro caso.</li>
 *   <li>{@code PUT /pacientes/{dni}} con {@code {nombre, apellidos, fechaNacimiento, telefono}}:
 *       200 si se modifica, 404 si no existe, 400 si los datos no son válidos.</li>
 * </ul>
 */
public class RutasModificacionPacientes implements Rutas {

    public static final String RUTA_PACIENTE = "/pacientes/{dni}";
    static final String PETICION_MAL_FORMADA =
            "La petición de modificación no tiene un formato válido.";

    private final ControladorModificacionPacientes controlador;

    public RutasModificacionPacientes(ControladorModificacionPacientes controlador) {
        this.controlador = Objects.requireNonNull(controlador, "El controlador es obligatorio");
    }

    @Override
    public void registrar(Javalin app) {
        app.get(RUTA_PACIENTE, this::consultar);
        app.put(RUTA_PACIENTE, this::modificar);
    }

    private void consultar(Context ctx) {
        responder(ctx, controlador.consultar(ctx.pathParam("dni")));
    }

    private void modificar(Context ctx) {
        DatosModificacionPaciente datos;
        try {
            datos = ctx.bodyAsClass(DatosModificacionPaciente.class);
        } catch (Exception e) {
            // Jackson lanza excepciones comprobadas (JSON inválido, fecha mal escrita...)
            // que Javalin no declara, por eso se captura Exception.
            datos = null;
        }
        if (datos == null) {
            ctx.status(HttpStatus.BAD_REQUEST).json(new ResultadoPaciente(false, false, PETICION_MAL_FORMADA, null));
            return;
        }
        responder(ctx, controlador.modificar(ctx.pathParam("dni"), datos));
    }

    private static void responder(Context ctx, ResultadoPaciente resultado) {
        HttpStatus estado = resultado.correcto() ? HttpStatus.OK
                : resultado.noEncontrado() ? HttpStatus.NOT_FOUND : HttpStatus.BAD_REQUEST;
        ctx.status(estado).json(resultado);
    }
}
