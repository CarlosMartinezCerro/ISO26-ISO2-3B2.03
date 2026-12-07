package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.rol.ClienteRoles;
import es.uclm.esi.iso2.radiodiagnostico.rol.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.rol.ResultadoRoles;
import es.uclm.esi.iso2.radiodiagnostico.rol.RolPermisos;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaConfigurarRoles;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * CdU34 · Configurar roles y permisos (MVC, D-007). Guarda los roles que ha devuelto el servidor para marcar
 * los permisos al cambiar de rol sin volver a pedirlos. Las reglas (por ejemplo, que el administrador no pierda
 * la gestión de roles) las comprueba el servidor (D-022).
 */
public class ControladorConfigurarRolesImpl implements ControladorConfigurarRoles {

    static final String MENSAJE_SIN_CONEXION =
            "No se ha podido conectar con el servidor. Inténtelo de nuevo más tarde.";
    static final String MENSAJE_SIN_ROLES = "Cargue primero los roles.";
    static final String MENSAJE_SIN_ROL = "Seleccione un rol.";

    private final VistaConfigurarRoles vista;
    private final ClienteRoles cliente;
    private List<RolPermisos> roles;

    public ControladorConfigurarRolesImpl(VistaConfigurarRoles vista, ClienteRoles cliente) {
        this.vista = Objects.requireNonNull(vista, "La vista es obligatoria");
        this.cliente = Objects.requireNonNull(cliente, "El cliente es obligatorio");
    }

    @Override
    public void cargar() {
        ResultadoRoles resultado = llamar(cliente::consultar);
        if (resultado == null) {
            return;
        }
        if (!resultado.correcto()) {
            vista.mostrarError(resultado.mensaje());
            return;
        }
        roles = new ArrayList<>(resultado.roles());
        vista.mostrarRoles(resultado.roles(), resultado.permisos());
    }

    /**
     * JavaFX también avisa cuando la lista se queda sin rol elegido (al cargar); en ese caso solo se
     * desmarcan las casillas, sin mostrar ningún error.
     */
    @Override
    public void seleccionarRol() {
        String codigo = vista.obtenerRolSeleccionado();
        RolPermisos elegido = roles == null || codigo == null ? null : buscar(codigo);
        vista.marcarPermisos(elegido == null ? List.of() : elegido.permisos());
    }

    @Override
    public void guardar() {
        RolPermisos elegido = rolElegido();
        if (elegido == null) {
            return;
        }
        List<String> marcados = vista.obtenerPermisosMarcados();
        actualizar(llamar(() -> cliente.configurar(elegido.rol(), marcados)));
    }

    @Override
    public void restablecer() {
        RolPermisos elegido = rolElegido();
        if (elegido == null) {
            return;
        }
        actualizar(llamar(() -> cliente.restablecer(elegido.rol())));
    }

    /** @return el rol elegido en la vista, ya cargado; si no, muestra el error y devuelve null */
    private RolPermisos rolElegido() {
        if (roles == null) {
            vista.mostrarError(MENSAJE_SIN_ROLES);
            return null;
        }
        String codigo = vista.obtenerRolSeleccionado();
        if (codigo == null) {
            vista.mostrarError(MENSAJE_SIN_ROL);
            return null;
        }
        RolPermisos elegido = buscar(codigo);
        if (elegido == null) {
            vista.mostrarError(MENSAJE_SIN_ROL);
        }
        return elegido;
    }

    private RolPermisos buscar(String codigo) {
        for (RolPermisos rol : roles) {
            if (rol.rol().equals(codigo)) {
                return rol;
            }
        }
        return null;
    }

    /** Tras guardar o restablecer: se apunta el rol como lo ha dejado el servidor y se marcan sus permisos. */
    private void actualizar(ResultadoRoles resultado) {
        if (resultado == null) {
            return;
        }
        if (!resultado.correcto()) {
            vista.mostrarError(resultado.mensaje());
            return;
        }
        for (RolPermisos guardado : resultado.roles()) {
            roles.replaceAll(rol -> rol.rol().equals(guardado.rol()) ? guardado : rol);
            vista.marcarPermisos(guardado.permisos());
        }
        vista.mostrarExito(resultado.mensaje());
    }

    /** @return la respuesta del servidor, o null si no la hay (y ya se ha mostrado el error de conexión) */
    private ResultadoRoles llamar(Supplier<ResultadoRoles> peticion) {
        try {
            ResultadoRoles resultado = peticion.get();
            if (resultado == null) {
                vista.mostrarError(MENSAJE_SIN_CONEXION);
            }
            return resultado;
        } catch (ErrorComunicacionException e) {
            vista.mostrarError(MENSAJE_SIN_CONEXION);
            return null;
        }
    }
}
