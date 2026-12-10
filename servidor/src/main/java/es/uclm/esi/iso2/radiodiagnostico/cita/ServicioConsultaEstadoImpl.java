package es.uclm.esi.iso2.radiodiagnostico.cita;

import es.uclm.esi.iso2.radiodiagnostico.prueba.RegistroMedicos;
import es.uclm.esi.iso2.radiodiagnostico.prueba.RepeticionSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.SolicitudSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.SolicitudSeguimientoRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.prueba.UsuarioNoMedicoException;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudPrueba;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudRepositorio;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Implementación del CdU14. No crea entidades ni repositorios: reutiliza las solicitudes de
 * seguimiento del CdU13 (con {@link RegistroMedicos} para comprobar el médico, como el CdU13) y
 * las citas del CdU25, CdU26 y CdU27.
 */
public class ServicioConsultaEstadoImpl implements ServicioConsultaEstado {

    /** Lista blanca, como en el CdU26: cualquier otro estado que se añada queda fuera de la agenda. */
    private static final Set<EstadoCita> ESTADOS_AGENDA = Set.of(EstadoCita.ASIGNADA, EstadoCita.CONFIRMADA);

    private static final Comparator<SolicitudMedico> ORDEN_SOLICITUDES = Comparator
            .comparing(SolicitudMedico::fechaPrevista, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(SolicitudMedico::id);

    private final SolicitudSeguimientoRepositorio seguimientos;
    private final SolicitudRepositorio diagnosticas;
    private final CitaRepositorio citas;
    private final RegistroMedicos medicos;

    public ServicioConsultaEstadoImpl(SolicitudSeguimientoRepositorio seguimientos,
                                      SolicitudRepositorio diagnosticas, CitaRepositorio citas,
                                      RegistroMedicos medicos) {
        this.seguimientos = Objects.requireNonNull(seguimientos,
                "El repositorio de solicitudes de seguimiento es obligatorio");
        this.diagnosticas = Objects.requireNonNull(diagnosticas,
                "El repositorio de solicitudes diagnósticas es obligatorio");
        this.citas = Objects.requireNonNull(citas, "El repositorio de citas es obligatorio");
        this.medicos = Objects.requireNonNull(medicos, "El registro de médicos es obligatorio");
    }

    @Override
    public List<SolicitudMedico> consultarSolicitudes(String dniMedico, EstadoSolicitud estado) {
        if (dniMedico == null || dniMedico.trim().isBlank()) {
            throw new DatosConsultaInvalidosException("El campo dniMedico es obligatorio.");
        }
        if (!medicos.esMedico(dniMedico)) {
            throw new UsuarioNoMedicoException("Solo un médico puede consultar el estado de sus solicitudes.");
        }
        // El CdU13 guarda el DNI del médico en mayúsculas y sin espacios.
        String dni = dniMedico.trim().toUpperCase(Locale.ROOT);

        List<SolicitudMedico> resultado = new java.util.ArrayList<>(diagnosticas.buscarPorMedico(dni).stream()
                .map(ServicioConsultaEstadoImpl::resumir)
                .toList());
        resultado.addAll(seguimientos.buscarPorMedico(dni).stream()
                .flatMap(solicitud -> solicitud.repeticiones().stream()
                        .map(repeticion -> resumir(solicitud, repeticion)))
                .toList());
        return resultado.stream()
                .filter(solicitud -> estado == null || solicitud.estado() == estado)
                .sorted(ORDEN_SOLICITUDES)
                .toList();
    }

    @Override
    public List<Cita> consultarAgenda(LocalDate desde, LocalDate hasta) {
        if (desde == null) {
            throw new DatosConsultaInvalidosException("El campo desde es obligatorio.");
        }
        if (hasta == null) {
            throw new DatosConsultaInvalidosException("El campo hasta es obligatorio.");
        }
        if (hasta.isBefore(desde)) {
            throw new DatosConsultaInvalidosException(
                    "La fecha hasta debe ser igual o posterior a la fecha desde.");
        }
        return citas.buscarEntreFechas(desde, hasta).stream()
                .filter(cita -> ESTADOS_AGENDA.contains(cita.estado()))
                .sorted(Comparator.comparing(Cita::fechaHora))
                .toList();
    }

    @Override
    public List<Cita> consultarAgenda(String dniMedico, LocalDate desde, LocalDate hasta) {
        if (dniMedico == null || dniMedico.isBlank() || !medicos.esMedico(dniMedico)) {
            throw new UsuarioNoMedicoException("Solo un médico autenticado puede consultar su agenda.");
        }
        String dni = dniMedico.trim().toUpperCase(Locale.ROOT);
        Set<String> propias = new java.util.HashSet<>();
        diagnosticas.buscarPorMedico(dni).forEach(s -> propias.add(s.id()));
        seguimientos.buscarPorMedico(dni).forEach(s -> propias.add(s.id()));
        return consultarAgenda(desde, hasta).stream().filter(cita -> propias.contains(cita.idSolicitud())).toList();
    }

    private static SolicitudMedico resumir(SolicitudSeguimiento solicitud, RepeticionSeguimiento repeticion) {
        return new SolicitudMedico(repeticion.id(), SolicitudMedico.SEGUIMIENTO, solicitud.dniPaciente(),
                solicitud.tipoPrueba(), solicitud.prioridad(), repeticion.fechaPrevista(), solicitud.id(),
                estadoDe(repeticion));
    }

    private static SolicitudMedico resumir(SolicitudPrueba solicitud) {
        return new SolicitudMedico(solicitud.id(), SolicitudMedico.DIAGNOSTICA, solicitud.dniPaciente(),
                solicitud.tipoPrueba(), solicitud.prioridad(), null, null, solicitud.estado());
    }

    /** Una repetición pendiente de cita es una solicitud PENDIENTE; una citada, CITADA. */
    private static EstadoSolicitud estadoDe(RepeticionSeguimiento repeticion) {
        return switch (repeticion.estado()) {
            case PENDIENTE_CITA -> EstadoSolicitud.PENDIENTE;
            case CITADA -> EstadoSolicitud.CITADA;
            case CANCELADA -> EstadoSolicitud.CANCELADA;
        };
    }
}
