package es.uclm.esi.iso2.radiodiagnostico.rol;

import java.util.Locale;
import java.util.Optional;

/**
 * Permisos que se pueden dar a un rol (CdU34, D-022). Cada permiso agrupa los casos de uso de un bloque
 * funcional del diagrama de casos de uso.
 */
public enum Permiso {
    CONSULTAR_CITAS("Consultar sus citas"),
    GESTIONAR_CITAS_PROPIAS("Confirmar, cambiar o cancelar sus citas"),
    RECIBIR_NOTIFICACIONES("Recibir notificaciones"),
    CONSULTAR_HISTORIAL("Consultar el historial y las pruebas de seguimiento"),
    SOLICITAR_PRUEBAS("Solicitar pruebas diagnósticas y de seguimiento"),
    GESTIONAR_SOLICITUDES("Consultar y gestionar sus solicitudes y la agenda"),
    CREAR_INFORMES_E_IMAGENES("Crear informes e imágenes"),
    CONSULTAR_INFORMES_E_IMAGENES("Consultar informes e imágenes"),
    REGISTRAR_REALIZACION("Registrar la realización de pruebas"),
    GESTIONAR_PACIENTES("Dar de alta, modificar y dar de baja pacientes"),
    GESTIONAR_CITAS("Asignar, reprogramar y cancelar citas"),
    GESTIONAR_AGENDAS("Gestionar agendas, listas de espera, prioridades y huecos"),
    GENERAR_INFORMES_OPERATIVOS("Generar informes operativos"),
    CONSULTAR_ESTADISTICAS("Consultar estadísticas"),
    CONFIGURAR_PARAMETROS("Configurar los parámetros del sistema"),
    GESTIONAR_ROLES_Y_PERMISOS("Gestionar roles y permisos"),
    AUDITAR_ACCESOS("Auditar actividades y accesos a datos clínicos");

    private final String descripcion;

    Permiso(String descripcion) {
        this.descripcion = descripcion;
    }

    /** @return la descripción del permiso para mostrarla al usuario */
    public String descripcion() {
        return descripcion;
    }

    /**
     * Busca un permiso por su código, sin distinguir mayúsculas y sin los espacios de los extremos.
     *
     * @return el permiso, o vacío si el texto es null o no es ningún permiso
     */
    public static Optional<Permiso> desdeCodigo(String codigo) {
        if (codigo == null) {
            return Optional.empty();
        }
        String limpio = codigo.trim().toUpperCase(Locale.ROOT);
        for (Permiso permiso : values()) {
            if (permiso.name().equals(limpio)) {
                return Optional.of(permiso);
            }
        }
        return Optional.empty();
    }
}
