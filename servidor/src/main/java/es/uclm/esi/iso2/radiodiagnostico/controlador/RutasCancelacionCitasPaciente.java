package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.autenticacion.IdentidadAutenticada;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosCancelacionCitaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoCancelacion;
import es.uclm.esi.iso2.radiodiagnostico.rol.Rol;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import java.util.Objects;

/**
 * Ruta REST del CdU4 (D-009): {@code POST /citas/{idCita}/cancelacion-paciente} con
 * {@code {"dniPaciente", "motivo"}}. Responde 200 si se cancela y 400 si se rechaza.
 */
public class RutasCancelacionCitasPaciente implements Rutas {

    public static final String RUTA_CANCELACION_PACIENTE = "/citas/{idCita}/cancelacion-paciente";
    static final String PETICION_MAL_FORMADA = "La petición de cancelación no tiene un formato válido.";

    private final ControladorCancelacionCitasPaciente controlador;

    public RutasCancelacionCitasPaciente(ControladorCancelacionCitasPaciente controlador) {
        this.controlador = Objects.requireNonNull(controlador, "El controlador es obligatorio");
    }

    @Override
    public void registrar(Javalin app) {
        app.post(RUTA_CANCELACION_PACIENTE, this::cancelarCita);
    }

    private void cancelarCita(Context ctx) {
        DatosCancelacionCitaPaciente datos;
        try {
            datos = ctx.bodyAsClass(DatosCancelacionCitaPaciente.class);
        } catch (Exception e) {
            // Jackson lanza excepciones comprobadas que Javalin no declara, por eso se captura Exception.
            ctx.status(HttpStatus.BAD_REQUEST).json(new ResultadoCancelacion(false, PETICION_MAL_FORMADA));
            return;
        }
        if (datos == null) {
            ctx.status(HttpStatus.BAD_REQUEST).json(new ResultadoCancelacion(false, PETICION_MAL_FORMADA));
            return;
        }
        IdentidadAutenticada identidad = ctx.attribute("identidadAutenticada");
        String dniPaciente = datos.dniPaciente();
        if (identidad != null && identidad.rol() == Rol.PACIENTE) {
            if (dniPaciente != null && !dniPaciente.isBlank()
                    && !dniPaciente.trim().equalsIgnoreCase(identidad.dniFuncional())) {
                ctx.status(HttpStatus.FORBIDDEN).json(new ResultadoCancelacion(false,
                        "No puede operar sobre citas de otro paciente."));
                return;
            }
            dniPaciente = identidad.dniFuncional();
        }
        ResultadoCancelacion resultado = controlador.cancelarCita(
                ctx.pathParam("idCita"), dniPaciente, datos.motivo());
        ctx.status(resultado.correcto() ? HttpStatus.OK : HttpStatus.BAD_REQUEST).json(resultado);
    }
}
