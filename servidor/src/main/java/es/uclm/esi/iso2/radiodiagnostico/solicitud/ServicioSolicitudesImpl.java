package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import es.uclm.esi.iso2.radiodiagnostico.prueba.RegistroMedicos;
import es.uclm.esi.iso2.radiodiagnostico.prueba.RegistroMedicosSimulado;

public class ServicioSolicitudesImpl implements ServicioSolicitudes {

    private final SolicitudRepositorio solicitudes;
    private final RegistroMedicos medicos;

    public ServicioSolicitudesImpl(SolicitudRepositorio solicitudes) {
        this(solicitudes, new RegistroMedicosSimulado());
    }

    public ServicioSolicitudesImpl(SolicitudRepositorio solicitudes, RegistroMedicos medicos) {
        this.solicitudes = Objects.requireNonNull(solicitudes,
                "El repositorio de solicitudes es obligatorio");
        this.medicos = Objects.requireNonNull(medicos, "El registro de médicos es obligatorio");
    }

    @Override
    public List<String> listarPruebasDisponibles() {
        return CatalogoPruebas.disponibles();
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
        if (!CatalogoPruebas.estaDisponible(tipoPrueba)) {
            throw new DatosSolicitudInvalidosException("La prueba seleccionada no está disponible.");
        }
        if (datos.prioridad() == null) {
            throw new DatosSolicitudInvalidosException("La prioridad es obligatoria.");
        }

        SolicitudPrueba solicitud = new SolicitudPrueba(
                "SOL-" + UUID.randomUUID(), dniPaciente.trim(), dniMedico, tipoPrueba,
                datos.prioridad(), EstadoSolicitud.PENDIENTE);
        solicitudes.guardar(solicitud);
        return solicitud;
    }
}
