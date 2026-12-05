package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import es.uclm.esi.iso2.radiodiagnostico.prueba.ServicioSolicitudSeguimiento;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

public class ServicioListaEsperaImpl implements ServicioListaEspera {

    private final ServicioSolicitudes servicioSolicitudes;
    private final ServicioSolicitudSeguimiento servicioSeguimientos;

    public ServicioListaEsperaImpl(ServicioSolicitudes servicioSolicitudes,
                                   ServicioSolicitudSeguimiento servicioSeguimientos) {
        this.servicioSolicitudes = Objects.requireNonNull(servicioSolicitudes,
                "El servicio de solicitudes es obligatorio");
        this.servicioSeguimientos = Objects.requireNonNull(servicioSeguimientos,
                "El servicio de seguimientos es obligatorio");
    }

    @Override
    public List<ResumenSolicitud> cargarSolicitudPendientes() {
        return Stream.concat(
                        servicioSolicitudes.listarSolicitudesPendientes().stream()
                                .map(ResumenSolicitud::deDiagnostica),
                        servicioSeguimientos.listarSolicitudesPendientes().stream()
                                .map(ResumenSolicitud::deSeguimiento))
                .sorted(Comparator.comparing(ResumenSolicitud::prioridad)
                        .thenComparing(ResumenSolicitud::tipo)
                        .thenComparing(ResumenSolicitud::idSolicitud))
                .toList();
    }

    @Override
    public void setPrioridad(TipoSolicitud tipo, String idSolicitud,
                             PrioridadSolicitud nuevaPrioridad) {
        if (tipo == null) {
            throw new DatosPrioridadInvalidosException("El tipo de solicitud es obligatorio.");
        }
        if (idSolicitud == null || idSolicitud.isBlank()) {
            throw new DatosPrioridadInvalidosException("El id de la solicitud es obligatorio.");
        }
        if (nuevaPrioridad == null) {
            throw new DatosPrioridadInvalidosException("La prioridad es obligatoria.");
        }

        String id = idSolicitud.trim();
        switch (tipo) {
            case DIAGNOSTICA -> servicioSolicitudes.setPrioridad(id, nuevaPrioridad);
            case SEGUIMIENTO -> servicioSeguimientos.setPrioridad(id, nuevaPrioridad);
        }
    }
}
