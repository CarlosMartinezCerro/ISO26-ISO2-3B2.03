package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import es.uclm.esi.iso2.radiodiagnostico.cita.SolicitudNoPendienteException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Implementación del CdU30. Reutiliza las solicitudes del CdU12 y su repositorio, y registra cada
 * cambio en {@link CambioPrioridadRepositorio}, como el CdU27 registra las cancelaciones.
 */
public class ServicioGestionPrioridadesImpl implements ServicioGestionPrioridades {

    /** Longitud máxima del motivo, la misma que el motivo de cancelación del CdU27 (D-016). */
    public static final int LONGITUD_MAXIMA_MOTIVO = 200;

    /**
     * El orden del enum ya es URGENTE, PREFERENTE, ORDINARIO. Con la misma prioridad, la más antigua
     * primero y las que no tienen fecha al final; el id solo desempata para que el orden sea estable.
     */
    private static final Comparator<SolicitudPrueba> ORDEN = Comparator
            .comparing(SolicitudPrueba::prioridad)
            .thenComparing(SolicitudPrueba::fechaSolicitud, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(SolicitudPrueba::id);

    private final SolicitudRepositorio solicitudes;
    private final CambioPrioridadRepositorio cambios;
    private final Clock reloj;

    public ServicioGestionPrioridadesImpl(SolicitudRepositorio solicitudes, CambioPrioridadRepositorio cambios) {
        this(solicitudes, cambios, Clock.systemDefaultZone());
    }

    /** El reloj se inyecta para poder probar la fecha del registro del cambio. */
    public ServicioGestionPrioridadesImpl(SolicitudRepositorio solicitudes, CambioPrioridadRepositorio cambios,
                                          Clock reloj) {
        this.solicitudes = Objects.requireNonNull(solicitudes, "El repositorio de solicitudes es obligatorio");
        this.cambios = Objects.requireNonNull(cambios, "El registro de cambios de prioridad es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    @Override
    public List<SolicitudPrueba> consultarPendientes(PrioridadSolicitud prioridad) {
        return solicitudes.buscarPorEstado(EstadoSolicitud.PENDIENTE).stream()
                .filter(solicitud -> prioridad == null || solicitud.prioridad() == prioridad)
                .sorted(ORDEN)
                .toList();
    }

    @Override
    public SolicitudPrueba cambiarPrioridad(String idSolicitud, PrioridadSolicitud nuevaPrioridad, String motivo) {
        if (idSolicitud == null || idSolicitud.trim().isBlank()) {
            throw new DatosPrioridadInvalidosException("El id de la solicitud es obligatorio.");
        }
        if (nuevaPrioridad == null) {
            throw new DatosPrioridadInvalidosException("La prioridad es obligatoria.");
        }
        // Se valida el mismo texto que se guarda: trim() quita también los caracteres de control.
        if (motivo == null || motivo.trim().isBlank()) {
            throw new DatosPrioridadInvalidosException("El motivo del cambio es obligatorio.");
        }
        String motivoLimpio = motivo.trim();
        if (motivoLimpio.length() > LONGITUD_MAXIMA_MOTIVO) {
            throw new DatosPrioridadInvalidosException(
                    "El motivo no puede tener más de " + LONGITUD_MAXIMA_MOTIVO + " caracteres.");
        }

        String id = idSolicitud.trim();
        SolicitudPrueba solicitud = solicitudes.buscarPorId(id)
                .orElseThrow(() -> new SolicitudNoEncontradaException("No existe la solicitud " + id + "."));
        if (solicitud.estado() != EstadoSolicitud.PENDIENTE) {
            throw new SolicitudNoPendienteException("La solicitud " + id
                    + " no está pendiente de cita: está " + solicitud.estado() + ".");
        }
        if (solicitud.prioridad() == nuevaPrioridad) {
            throw new DatosPrioridadInvalidosException(
                    "La solicitud " + id + " ya tiene la prioridad " + nuevaPrioridad + ".");
        }

        // TODO(permisos): cuando exista el inicio de sesión, permitirlo solo al personal administrativo.
        // PX-1: el repositorio comprueba y cambia en un solo paso. Si otra operación la ha citado,
        // cancelado o cambiado entretanto, no se pisa su cambio.
        if (!solicitudes.cambiarPrioridadPendiente(id, solicitud.prioridad(), nuevaPrioridad)) {
            throw new SolicitudNoPendienteException("La solicitud " + id + " ha cambiado mientras se modificaba:"
                    + " ya no está pendiente con la prioridad " + solicitud.prioridad() + ".");
        }
        try {
            cambios.guardar(new CambioPrioridad(id, solicitud.prioridad(), nuevaPrioridad, motivoLimpio,
                    LocalDateTime.now(reloj)));
        } catch (RuntimeException e) {
            // Todo o nada (SU-6): sin registro del cambio, la solicitud vuelve a su prioridad, pero solo si
            // sigue PENDIENTE con la nueva prioridad (PX-1): si otra operación la ha cambiado, se respeta.
            solicitudes.cambiarPrioridadPendiente(id, nuevaPrioridad, solicitud.prioridad());
            throw e;
        }
        return solicitud.conPrioridad(nuevaPrioridad);
    }
}
