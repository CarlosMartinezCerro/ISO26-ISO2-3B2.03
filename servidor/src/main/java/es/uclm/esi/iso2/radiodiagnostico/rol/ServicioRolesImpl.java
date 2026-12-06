package es.uclm.esi.iso2.radiodiagnostico.rol;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Implementación del CdU34 con las reglas de D-022. */
public class ServicioRolesImpl implements ServicioRoles {

    static final String ROL_OBLIGATORIO = "El campo rol es obligatorio.";
    static final String PERMISOS_OBLIGATORIOS = "La lista de permisos es obligatoria.";
    static final String PERMISO_VACIO = "La lista de permisos tiene un permiso vacío.";
    static final String ADMINISTRADOR_SIN_GESTION =
            "El administrador tiene que conservar el permiso «Gestionar roles y permisos».";

    private final RolRepositorio repositorio;

    public ServicioRolesImpl(RolRepositorio repositorio) {
        this.repositorio = Objects.requireNonNull(repositorio, "El repositorio de roles es obligatorio");
    }

    @Override
    public List<RolPermisos> consultar() {
        Map<Rol, Set<Permiso>> todos = repositorio.todos();
        return todos.entrySet().stream()
                .map(entrada -> RolPermisos.de(entrada.getKey(), entrada.getValue()))
                .toList();
    }

    @Override
    public RolPermisos configurar(String codigoRol, List<String> codigosPermisos) {
        Rol rol = rol(codigoRol);
        if (codigosPermisos == null) {
            throw new DatosRolInvalidosException(PERMISOS_OBLIGATORIOS);
        }
        Set<Permiso> permisos = EnumSet.noneOf(Permiso.class);
        for (String codigo : codigosPermisos) {
            if (codigo == null || codigo.isBlank()) {
                throw new DatosRolInvalidosException(PERMISO_VACIO);
            }
            permisos.add(Permiso.desdeCodigo(codigo).orElseThrow(
                    () -> new DatosRolInvalidosException("No existe el permiso " + codigo.trim() + ".")));
        }
        // Si el administrador pierde este permiso nadie podría volver a dárselo (D-022).
        if (rol == Rol.ADMINISTRADOR && !permisos.contains(Permiso.GESTIONAR_ROLES_Y_PERMISOS)) {
            throw new ConfiguracionRolConflictoException(ADMINISTRADOR_SIN_GESTION);
        }
        repositorio.guardar(rol, permisos);
        return RolPermisos.de(rol, permisos);
    }

    @Override
    public RolPermisos restablecer(String codigoRol) {
        Rol rol = rol(codigoRol);
        Set<Permiso> permisos = PermisosPorDefecto.de(rol);
        repositorio.guardar(rol, permisos);
        return RolPermisos.de(rol, permisos);
    }

    @Override
    public boolean tienePermiso(Rol rol, Permiso permiso) {
        if (rol == null || permiso == null) {
            return false;
        }
        return repositorio.permisos(rol).contains(permiso);
    }

    private static Rol rol(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new DatosRolInvalidosException(ROL_OBLIGATORIO);
        }
        return Rol.desdeCodigo(codigo).orElseThrow(
                () -> new RolNoEncontradoException("No existe el rol " + codigo.trim() + "."));
    }
}
