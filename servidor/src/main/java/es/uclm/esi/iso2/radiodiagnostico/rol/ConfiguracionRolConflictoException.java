package es.uclm.esi.iso2.radiodiagnostico.rol;

/** CdU34 · La configuración dejaría el sistema sin poder gestionar roles y permisos (409). */
public class ConfiguracionRolConflictoException extends RuntimeException {

    public ConfiguracionRolConflictoException(String mensaje) {
        super(mensaje);
    }
}
