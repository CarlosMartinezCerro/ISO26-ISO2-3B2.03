package es.uclm.esi.iso2.radiodiagnostico.rol;

import java.util.Locale;
import java.util.Optional;

/** Roles de los usuarios del sistema: los actores del diagrama de casos de uso (CdU34, D-024). */
public enum Rol {
    PACIENTE("Paciente"),
    MEDICO("Médico"),
    PERSONAL_ADMINISTRATIVO("Personal administrativo"),
    ADMINISTRADOR("Administrador");

    private final String nombre;

    Rol(String nombre) {
        this.nombre = nombre;
    }

    /** @return el nombre del rol para mostrarlo al usuario */
    public String nombre() {
        return nombre;
    }

    /**
     * Busca un rol por su código ({@code MEDICO}), sin distinguir mayúsculas y sin los espacios de los extremos.
     *
     * @return el rol, o vacío si el texto es null o no es ningún rol
     */
    public static Optional<Rol> desdeCodigo(String codigo) {
        if (codigo == null) {
            return Optional.empty();
        }
        String limpio = codigo.trim().toUpperCase(Locale.ROOT);
        for (Rol rol : values()) {
            if (rol.name().equals(limpio)) {
                return Optional.of(rol);
            }
        }
        return Optional.empty();
    }
}
