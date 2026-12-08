package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.ParametrosSistema;
import es.uclm.esi.iso2.radiodiagnostico.prueba.RegistroMedicos;
import es.uclm.esi.iso2.radiodiagnostico.prueba.RegistroMedicosSimulado;

public class ServicioSolicitudesImpl implements ServicioSolicitudes {

    private final SolicitudRepositorio solicitudes;
    private final RegistroMedicos medicos;
    private final Clock reloj;
    private final ParametrosSistema parametros;

    public ServicioSolicitudesImpl(SolicitudRepositorio solicitudes) {
        this(solicitudes, new RegistroMedicosSimulado());
    }

    public ServicioSolicitudesImpl(SolicitudRepositorio solicitudes, RegistroMedicos medicos) {
        this(solicitudes, medicos, Clock.systemDefaultZone());
    }

    /** CdU30: el reloj fija la fecha de la solicitud, que se usa para ordenar por antigüedad. */
    public ServicioSolicitudesImpl(SolicitudRepositorio solicitudes, RegistroMedicos medicos, Clock reloj) {
        this(solicitudes, medicos, reloj, ParametrosSistema.POR_DEFECTO);
    }

    /**
     * CdU33 (D-026): los tipos de prueba se leen del catálogo configurado. Sin él se usa el catálogo por
     * defecto, que tiene los mismos tipos y en el mismo orden que {@link CatalogoPruebas}.
     */
    public ServicioSolicitudesImpl(SolicitudRepositorio solicitudes, RegistroMedicos medicos, Clock reloj,
                                   ParametrosSistema parametros) {
        this.solicitudes = Objects.requireNonNull(solicitudes,
                "El repositorio de solicitudes es obligatorio");
        this.medicos = Objects.requireNonNull(medicos, "El registro de médicos es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
        this.parametros = Objects.requireNonNull(parametros, "Los parámetros son obligatorios");
    }

    @Override
    public List<String> listarPruebasDisponibles() {
        return parametros.tiposDisponibles();
    }

    @Override
    public SolicitudPrueba solicitar(String dniPaciente, DatosSolicitudPrueba datos) {
        if (dniPaciente == null || dniPaciente.isBlank()) {
            throw new DatosSolicitudInvalidosException("El paciente identificado es obligatorio.");
        }
        if (datos == null) {
            throw new DatosSolicitudInvalidosException("Los datos de la solicitud son obligatorios.");
        }
        if (datos.dniMedico() == null || datos.dniMedico().isBlank()) {
            throw new DatosSolicitudInvalidosException("El médico responsable es obligatorio.");
        }
        String dniMedico = datos.dniMedico().trim();
        if (!medicos.esMedico(dniMedico)) {
            throw new DatosSolicitudInvalidosException("El médico indicado no está registrado.");
        }
        if (datos.tipoPrueba() == null || datos.tipoPrueba().isBlank()) {
            throw new DatosSolicitudInvalidosException("El tipo de prueba es obligatorio.");
        }
        String tipoPrueba = datos.tipoPrueba().trim();
        // Mismo criterio que CatalogoPruebas: el nombre tal cual, sin los espacios de los extremos.
        if (!parametros.tiposDisponibles().contains(tipoPrueba)) {
            throw new DatosSolicitudInvalidosException("La prueba seleccionada no está disponible.");
        }
        if (datos.prioridad() == null) {
            throw new DatosSolicitudInvalidosException("La prioridad es obligatoria.");
        }

        SolicitudPrueba solicitud = new SolicitudPrueba(
                "SOL-" + UUID.randomUUID(), dniPaciente.trim(), dniMedico, tipoPrueba,
                datos.prioridad(), EstadoSolicitud.PENDIENTE, LocalDateTime.now(reloj));
        solicitudes.guardar(solicitud);
        return solicitud;
    }

    @Override
    public List<SolicitudPrueba> listarSolicitudesPendientes() {
        return solicitudes.buscarPorEstado(EstadoSolicitud.PENDIENTE);
    }

    @Override
    public SolicitudPrueba setPrioridad(String idSolicitud, PrioridadSolicitud nuevaPrioridad) {
        if (idSolicitud == null || idSolicitud.isBlank()) {
            throw new DatosSolicitudInvalidosException("El id de la solicitud es obligatorio.");
        }
        if (nuevaPrioridad == null) {
            throw new DatosSolicitudInvalidosException("La prioridad es obligatoria.");
        }

        String id = idSolicitud.trim();
        SolicitudPrueba solicitud = solicitudes.buscarPorId(id)
                .orElseThrow(() -> new SolicitudNoEncontradaException(
                        "No existe la solicitud " + id + "."));
        if (solicitud.prioridad() == nuevaPrioridad) {
            return solicitud;
        }

        SolicitudPrueba actualizada = solicitud.conPrioridad(nuevaPrioridad);
        solicitudes.guardar(actualizada);
        return actualizada;
    }

    @Override
    public int getNumSolicitudes() {
        return solicitudes.contar();
    }

    @Override
    public Map<PrioridadSolicitud, Integer> getPrioridadSolicitudes() {
        return solicitudes.contarPorPrioridad();
    }
}
