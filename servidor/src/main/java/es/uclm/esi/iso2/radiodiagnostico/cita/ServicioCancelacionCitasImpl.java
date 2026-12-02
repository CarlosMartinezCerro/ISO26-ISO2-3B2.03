package es.uclm.esi.iso2.radiodiagnostico.cita;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudPrueba;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudRepositorio;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

public class ServicioCancelacionCitasImpl implements ServicioCancelacionCitas {

    private final CitaRepositorio citas;
    private final SolicitudRepositorio solicitudes;
    private final CancelacionRepositorio cancelaciones;
    private final Clock reloj;

    public ServicioCancelacionCitasImpl(CitaRepositorio citas, SolicitudRepositorio solicitudes,
                                        CancelacionRepositorio cancelaciones) {
        this(citas, solicitudes, cancelaciones, Clock.systemDefaultZone());
    }

    /** El reloj decide qué citas ya han pasado; los tests le pasan uno fijo. */
    public ServicioCancelacionCitasImpl(CitaRepositorio citas, SolicitudRepositorio solicitudes,
                                        CancelacionRepositorio cancelaciones, Clock reloj) {
        this.citas = Objects.requireNonNull(citas, "El repositorio de citas es obligatorio");
        this.solicitudes = Objects.requireNonNull(solicitudes, "El repositorio de solicitudes es obligatorio");
        this.cancelaciones = Objects.requireNonNull(cancelaciones, "El repositorio de cancelaciones es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    @Override
    public Cancelacion cancelarCita(String idCita, String motivo) {
        obligatorio(idCita, "código de la cita");
        obligatorio(motivo, "motivo");
        String id = idCita.trim();
        String motivoLimpio = motivo.trim();
        if (motivoLimpio.length() > LONGITUD_MAXIMA_MOTIVO) {
            throw new DatosCancelacionInvalidosException("El motivo no puede superar los "
                    + LONGITUD_MAXIMA_MOTIVO + " caracteres.");
        }

        Cita cita = citas.buscarPorId(id)
                .orElseThrow(() -> new CitaNoEncontradaException("No existe la cita " + id + "."));
        if (cita.estado() == EstadoCita.CANCELADA) {
            throw new CitaNoCancelableException("La cita " + id + " ya está cancelada.");
        }
        // Solo se cancelan las citas pendientes de realizar (lista blanca): una REALIZADA (CdU20),
        // o cualquier estado que añadan otros casos de uso, no se puede cancelar.
        if (cita.estado() != EstadoCita.ASIGNADA && cita.estado() != EstadoCita.CONFIRMADA) {
            throw new CitaNoCancelableException("La cita " + id
                    + " no se puede cancelar porque está " + cita.estado() + ".");
        }
        LocalDateTime ahora = LocalDateTime.now(reloj);
        if (cita.fechaHora().isBefore(ahora)) {
            throw new CitaNoCancelableException("La cita " + id
                    + " no se puede cancelar porque ya ha pasado.");
        }

        Cita cancelada = new Cita(cita.id(), cita.idSolicitud(), cita.dniPaciente(),
                cita.tipoPrueba(), cita.fechaHora(), cita.sala(), EstadoCita.CANCELADA);
        Optional<SolicitudPrueba> solicitud = solicitudes.buscarPorId(cita.idSolicitud());

        // O se guarda todo (cita, solicitud y registro de la cancelación) o nada: si falla un paso,
        // se deshacen los anteriores (igual que en el CdU25).
        Cancelacion cancelacion = new Cancelacion(cancelada, motivoLimpio, ahora);
        citas.actualizar(cancelada);
        try {
            solicitud.ifPresent(s -> solicitudes.guardar(s.conEstado(EstadoSolicitud.CANCELADA)));
        } catch (RuntimeException e) {
            citas.actualizar(cita);
            throw e;
        }
        try {
            cancelaciones.guardar(cancelacion);
        } catch (RuntimeException e) {
            // PF-1: sin registro de la cancelación, la cita y la solicitud vuelven a como estaban.
            solicitud.ifPresent(solicitudes::guardar);
            citas.actualizar(cita);
            throw e;
        }
        return cancelacion;
    }

    private void obligatorio(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new DatosCancelacionInvalidosException("El campo " + campo + " es obligatorio.");
        }
    }
}
