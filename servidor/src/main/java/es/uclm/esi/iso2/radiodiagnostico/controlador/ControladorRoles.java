package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.rol.ConfiguracionRolConflictoException;
import es.uclm.esi.iso2.radiodiagnostico.rol.DatosPermisosRol;
import es.uclm.esi.iso2.radiodiagnostico.rol.DatosRolInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.rol.ResultadoRoles;
import es.uclm.esi.iso2.radiodiagnostico.rol.RolNoEncontradoException;
import es.uclm.esi.iso2.radiodiagnostico.rol.RolPermisos;
import es.uclm.esi.iso2.radiodiagnostico.rol.ServicioRoles;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Controlador del servidor para el CdU34 · Configurar roles y permisos. Convierte las excepciones del modelo en
 * una respuesta con el código HTTP que corresponde (D-024): 200, 400, 404, 409 o 500, como el CdU28 (D-021).
 */
public class ControladorRoles {

    /** Respuesta del controlador: el código HTTP y el cuerpo. No depende de Javalin para poder probarla sola. */
    public record Respuesta(int codigo, ResultadoRoles resultado) {
    }

    static final int OK = 200;
    static final int PETICION_INCORRECTA = 400;
    static final int NO_ENCONTRADO = 404;
    static final int CONFLICTO = 409;
    static final int ERROR_SERVIDOR = 500;

    static final String ERROR_INTERNO = "No se han podido gestionar los roles. Inténtelo de nuevo más tarde.";
    static final String FALTAN_DATOS = "Faltan los permisos del rol.";

    private final ServicioRoles servicio;

    public ControladorRoles(ServicioRoles servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de roles es obligatorio");
    }

    public Respuesta consultar() {
        return ejecutar(() -> {
            List<RolPermisos> roles = servicio.consultar();
            return ResultadoRoles.correcto("Hay " + roles.size() + " rol(es) configurados.", roles);
        });
    }

    public Respuesta configurar(String rol, DatosPermisosRol datos) {
        return ejecutar(() -> {
            if (datos == null) {
                throw new DatosRolInvalidosException(FALTAN_DATOS);
            }
            RolPermisos guardado = servicio.configurar(rol, datos.permisos());
            return ResultadoRoles.correcto("Permisos del rol " + guardado.nombre() + " guardados: "
                    + guardado.permisos().size() + " permiso(s).", List.of(guardado));
        });
    }

    public Respuesta restablecer(String rol) {
        return ejecutar(() -> {
            RolPermisos restablecido = servicio.restablecer(rol);
            return ResultadoRoles.correcto("Permisos del rol " + restablecido.nombre()
                    + " restablecidos: " + restablecido.permisos().size() + " permiso(s).",
                    List.of(restablecido));
        });
    }

    private static Respuesta ejecutar(Supplier<ResultadoRoles> operacion) {
        try {
            return new Respuesta(OK, operacion.get());
        } catch (DatosRolInvalidosException e) {
            return error(PETICION_INCORRECTA, e.getMessage());
        } catch (RolNoEncontradoException e) {
            return error(NO_ENCONTRADO, e.getMessage());
        } catch (ConfiguracionRolConflictoException e) {
            return error(CONFLICTO, e.getMessage());
        } catch (RuntimeException e) {
            // Fallo del repositorio u otro imprevisto: mensaje genérico, sin detalles internos.
            return error(ERROR_SERVIDOR, ERROR_INTERNO);
        }
    }

    private static Respuesta error(int codigo, String mensaje) {
        return new Respuesta(codigo, ResultadoRoles.error(mensaje));
    }
}
