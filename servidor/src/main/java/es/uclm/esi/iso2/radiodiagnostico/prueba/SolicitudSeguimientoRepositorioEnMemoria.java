
package es.uclm.esi.iso2.radiodiagnostico.prueba;

import java.util.LinkedHashMap;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;

public class SolicitudSeguimientoRepositorioEnMemoria implements SolicitudSeguimientoRepositorio {

    private final Map<String, SolicitudSeguimiento> solicitudes = new LinkedHashMap<>();

    @Override
    public synchronized Optional<SolicitudSeguimiento> buscarPorId(String id) {
        return Optional.ofNullable(solicitudes.get(id));
    }

    @Override
    public List<SolicitudSeguimiento> buscarTodas() {
        return List.copyOf(solicitudes.values());
    }

    @Override
    public synchronized List<SolicitudSeguimiento> buscarPorPaciente(String dniPaciente) {
        return solicitudes.values().stream()
                .filter(solicitud -> solicitud.dniPaciente().equalsIgnoreCase(dniPaciente))
                .toList();
    }

    @Override
    public synchronized List<SolicitudSeguimiento> buscarPorMedico(String dniMedico) {
        return solicitudes.values().stream()
                .filter(solicitud -> solicitud.dniMedico().equalsIgnoreCase(dniMedico))
                .toList();
    }

    @Override
    public synchronized void guardar(SolicitudSeguimiento solicitud) {
        solicitudes.put(solicitud.id(), solicitud);
    }

    @Override
    public synchronized int contar() {
        return solicitudes.size();
    }

    @Override
    public synchronized Map<PrioridadSolicitud, Integer> contarPorPrioridad() {
        Map<PrioridadSolicitud, Integer> resultado = new EnumMap<>(PrioridadSolicitud.class);
        for (PrioridadSolicitud prioridad : PrioridadSolicitud.values()) {
            resultado.put(prioridad, 0);
        }
        solicitudes.values().forEach(solicitud -> resultado.merge(solicitud.prioridad(), 1, Integer::sum));
        return resultado;
    }
}

