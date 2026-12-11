package es.uclm.esi.iso2.radiodiagnostico.autenticacion;

import es.uclm.esi.iso2.radiodiagnostico.rol.Rol;
import java.util.Objects;

/** Cuenta autenticable vinculada a un usuario funcional del sistema. */
public record Cuenta(String identificador, String hashContrasena, String sal,
                     String dniFuncional, Rol rol, boolean habilitada) {
    public Cuenta {
        Objects.requireNonNull(identificador);
        Objects.requireNonNull(hashContrasena);
        Objects.requireNonNull(sal);
        Objects.requireNonNull(dniFuncional);
        Objects.requireNonNull(rol);
    }
}
