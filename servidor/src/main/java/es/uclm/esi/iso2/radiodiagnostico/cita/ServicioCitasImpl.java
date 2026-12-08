package es.uclm.esi.iso2.radiodiagnostico.cita;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudPrueba;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudRepositorio;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Map;

public class ServicioCitasImpl implements ServicioCitas {

    private final SolicitudRepositorio solicitudes;
    private final CitaRepositorio citas;
    private final Clock reloj;
    /** CdU31 (D-027): huecos bloqueados en los que no se asignan citas (PX-3 del CdU28). */
    private final BloqueoHuecoRepositorio bloqueos;

    public ServicioCitasImpl(SolicitudRepositorio solicitudes, CitaRepositorio citas) {
        this(solicitudes, citas, Clock.systemDefaultZone());
    }

    /** El reloj se inyecta para poder probar la regla de "fecha futura". */
    public ServicioCitasImpl(SolicitudRepositorio solicitudes, CitaRepositorio citas, Clock reloj) {
        this(solicitudes, citas, reloj, new BloqueoHuecoRepositorioEnMemoria());
    }

    /** CdU31: con los huecos bloqueados del servicio de huecos, para no asignar citas en ellos. */
    public ServicioCitasImpl(SolicitudRepositorio solicitudes, CitaRepositorio citas, Clock reloj,
                             BloqueoHuecoRepositorio bloqueos) {
        this.solicitudes = Objects.requireNonNull(solicitudes, "El repositorio de solicitudes es obligatorio");
        this.citas = Objects.requireNonNull(citas, "El repositorio de citas es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
        this.bloqueos = Objects.requireNonNull(bloqueos, "El repositorio de bloqueos es obligatorio");
    }

    @Override
    public List<SolicitudPrueba> listarSolicitudesPendientes() {
        return solicitudes.buscarPorEstado(EstadoSolicitud.PENDIENTE).stream()
                .sorted(Comparator.comparing(SolicitudPrueba::prioridad))
                .toList();
    }

    @Override
    public Cita asignarCita(DatosAsignacionCita datos) {
        validar(datos);
        // PF-1: se recortan los textos, para que " SALA-RX-1 " sea la misma sala que "SALA-RX-1".
        String idSolicitud = datos.idSolicitud().trim();
        String sala = datos.sala().trim();

        SolicitudPrueba solicitud = solicitudes.buscarPorId(idSolicitud)
                .orElseThrow(() -> new SolicitudNoEncontradaException(
                        "No existe la solicitud " + idSolicitud + "."));
        if (solicitud.estado() != EstadoSolicitud.PENDIENTE) {
            throw new SolicitudNoPendienteException(
                    "La solicitud " + solicitud.id() + " ya tiene una cita asignada.");
        }
        if (citas.existeCitaEn(sala, datos.fechaHora())) {
            throw new HuecoOcupadoException("La sala " + sala
                    + " ya está ocupada el " + datos.fechaHora() + ".");
        }
        if (bloqueos.existeBloqueo(sala, datos.fechaHora(), Cita.DURACION)) {
            throw new HuecoBloqueadoException("La sala " + sala
                    + " tiene un hueco bloqueado el " + datos.fechaHora() + ".");
        }

        Cita cita = new Cita("CITA-" + solicitud.id(), solicitud.id(), solicitud.dniPaciente(),
                solicitud.tipoPrueba(), datos.fechaHora(), sala, EstadoCita.ASIGNADA);
        // PF-3: o se guardan las dos cosas o ninguna. Primero se marca la solicitud; si después
        // falla guardar la cita, se deja la solicitud como estaba.
        solicitudes.guardar(solicitud.conEstado(EstadoSolicitud.CITADA));
        try {
            citas.guardar(cita);
        } catch (RuntimeException e) {
            solicitudes.guardar(solicitud);
            throw e;
        }
        return cita;
    }

    @Override
    public Optional<Cita> buscarCitaPorSolicitud(String idSolicitud) {
        return citas.buscarPorSolicitud(idSolicitud);
    }

    @Override
    public List<Cita> buscarCitasPorPaciente(String dniPaciente) {
        return citas.buscarPorDniPaciente(dniPaciente);
    }

    @Override
    public int getNumCitas() {
        return citas.contar();
    }

    @Override
    public Map<EstadoCita, Integer> getEstadosCitas() {
        return citas.contarPorEstado();
    }

    private void validar(DatosAsignacionCita datos) {
        if (datos == null) {
            throw new DatosAsignacionInvalidosException("Los datos de la cita son obligatorios.");
        }
        validarTexto(datos.idSolicitud(), "idSolicitud");
        validarTexto(datos.sala(), "sala");
        if (datos.fechaHora() == null) {
            throw new DatosAsignacionInvalidosException("El campo fechaHora es obligatorio.");
        }
        if (!datos.fechaHora().isAfter(LocalDateTime.now(reloj))) {
            throw new DatosAsignacionInvalidosException(
                    "El campo fechaHora debe ser una fecha futura.");
        }
    }

    private void validarTexto(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new DatosAsignacionInvalidosException("El campo " + campo + " es obligatorio.");
        }
    }
}
