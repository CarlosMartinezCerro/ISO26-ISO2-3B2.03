package es.uclm.esi.iso2.radiodiagnostico.rol;

import static es.uclm.esi.iso2.radiodiagnostico.rol.Permiso.*;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Permisos con los que arranca cada rol y a los que vuelve al restablecerlo (CdU34, D-022). Salen del diagrama
 * de casos de uso: el médico hereda del usuario de historial, que hereda del paciente.
 */
public final class PermisosPorDefecto {

    private static final Map<Rol, Set<Permiso>> PERMISOS = new EnumMap<>(Rol.class);

    static {
        Set<Permiso> paciente = EnumSet.of(CONSULTAR_CITAS, GESTIONAR_CITAS_PROPIAS, RECIBIR_NOTIFICACIONES,
                CONSULTAR_HISTORIAL);
        Set<Permiso> medico = EnumSet.copyOf(paciente);
        medico.addAll(EnumSet.of(SOLICITAR_PRUEBAS, GESTIONAR_SOLICITUDES, CREAR_INFORMES_E_IMAGENES,
                CONSULTAR_INFORMES_E_IMAGENES, REGISTRAR_REALIZACION, CONSULTAR_ESTADISTICAS));
        PERMISOS.put(Rol.PACIENTE, paciente);
        PERMISOS.put(Rol.MEDICO, medico);
        PERMISOS.put(Rol.PERSONAL_ADMINISTRATIVO, EnumSet.of(GESTIONAR_PACIENTES, GESTIONAR_CITAS,
                GESTIONAR_AGENDAS, GENERAR_INFORMES_OPERATIVOS));
        PERMISOS.put(Rol.ADMINISTRADOR, EnumSet.of(CONSULTAR_ESTADISTICAS, CONFIGURAR_PARAMETROS,
                GESTIONAR_ROLES_Y_PERMISOS, AUDITAR_ACCESOS));
    }

    private PermisosPorDefecto() {
    }

    /** @return una copia de los permisos por defecto del rol (se puede modificar sin afectar a esta clase) */
    public static Set<Permiso> de(Rol rol) {
        return EnumSet.copyOf(PERMISOS.get(rol));
    }

    /** @return todos los roles con sus permisos por defecto, sin poder modificarlos */
    public static Map<Rol, Set<Permiso>> todos() {
        Map<Rol, Set<Permiso>> copia = new EnumMap<>(Rol.class);
        PERMISOS.forEach((rol, permisos) -> copia.put(rol, Collections.unmodifiableSet(EnumSet.copyOf(permisos))));
        return Collections.unmodifiableMap(copia);
    }
}
